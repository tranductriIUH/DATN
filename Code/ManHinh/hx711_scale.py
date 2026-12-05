"""Driver can tai trong HX711 cho MicroPython (ESP32 + Raspberry Pi Pico 2 W).

Chan mac dinh theo nen tang:
  - ESP32 (test)       : DOUT=GPIO16, PD_SCK=GPIO17 (khong trung TFT va MPR121)
  - Pico 2 W (MainBoard SmartBinIoT_SCH.pdf): DOUT=GP26, PD_SCK=GP27
"""

import json
import sys
import time

try:
    import machine
    from machine import Pin
except ImportError:
    machine = None
    Pin = None


def default_hx711_pins():
    """Tra ve (dout_pin, sck_pin) mac dinh theo ESP32 hoac Pico 2 W."""
    if sys.platform == "esp32":
        return 16, 17
    return 26, 27


def _ticks_ms():
    return time.ticks_ms() if hasattr(time, "ticks_ms") else int(time.monotonic() * 1000)


def _ticks_diff(a, b):
    return time.ticks_diff(a, b) if hasattr(time, "ticks_diff") else (a - b)


def _sleep_ms(ms):
    if hasattr(time, "sleep_ms"):
        time.sleep_ms(ms)
    else:
        time.sleep(ms / 1000.0)


def _sleep_us(us):
    if hasattr(time, "sleep_us"):
        time.sleep_us(us)


def decode_signed_24bit(raw_u24):
    raw_u24 &= 0xFFFFFF
    if raw_u24 & 0x800000:
        return raw_u24 - 0x1000000
    return raw_u24


def trimmed_mean(values):
    n = len(values)
    if n == 0:
        return None
    vals = sorted(values)
    if n >= 5:
        cut = max(1, n // 5)
        vals = vals[cut : n - cut]
    return sum(vals) / float(len(vals))


class HX711Scale:
    def __init__(
        self,
        dout_pin=None,
        sck_pin=None,
        gain=128,
        timeout_ms=250,
        calib_path="hx711_calib.json",
        pin_factory=None,
    ):
        def_dout, def_sck = default_hx711_pins()
        self.dout_num = def_dout if dout_pin is None else dout_pin
        self.sck_num = def_sck if sck_pin is None else sck_pin
        self.gain_pulses = {128: 1, 64: 3, 32: 2}.get(gain, 1)
        self.timeout_ms = timeout_ms
        self.calib_path = calib_path
        self.offset = 0.0
        self.scale = 1.0  # counts / gram (cap nhat sau khi hieu chuan bang vat mau)
        self.calibrated = False

        make_pin = pin_factory or Pin
        if make_pin is None:
            raise RuntimeError("Can chay tren MicroPython hoac truyen pin_factory")
        self.dout = make_pin(self.dout_num, make_pin.IN)
        self.sck = make_pin(self.sck_num, make_pin.OUT)
        self.sck.value(0)

        self.load_calib(calib_path)

    def load_calib(self, path=None):
        p = self.calib_path if path is None else path
        try:
            with open(p, "r") as f:
                data = json.load(f)
            sc = float(data.get("scale", 0.0))
            if abs(sc) > 1e-6:
                self.scale = sc
                self.calibrated = True
                if "offset" in data:
                    self.offset = float(data["offset"])
                return True
        except Exception:
            pass
        return False

    def save_calib(self, path=None):
        p = self.calib_path if path is None else path
        data = {
            "scale": round(self.scale, 6),
            "offset": round(self.offset, 2),
        }
        with open(p, "w") as f:
            json.dump(data, f)
        return p

    def power_cycle_reset(self):
        """Giu PD_SCK HIGH > 60us de reset HX711 khoi trang thai treo."""
        self.sck.value(1)
        _sleep_us(100)
        self.sck.value(0)
        _sleep_ms(120)

    def is_ready(self):
        return self.dout.value() == 0

    def read_raw_once(self):
        t0 = _ticks_ms()
        while self.dout.value() != 0:
            if _ticks_diff(_ticks_ms(), t0) > self.timeout_ms:
                return None
            _sleep_ms(1)

        # Boc ngat CPU de xung SCK khong bi keo dai > 60us (tranh HX711 tu vao Power-Down)
        irq_state = machine.disable_irq() if (machine is not None and hasattr(machine, "disable_irq")) else None
        try:
            u24 = 0
            for _ in range(24):
                self.sck.value(1)
                _sleep_us(1)
                u24 = (u24 << 1) | (self.dout.value() & 1)
                self.sck.value(0)
                _sleep_us(1)
            for _ in range(self.gain_pulses):
                self.sck.value(1)
                _sleep_us(1)
                self.sck.value(0)
                _sleep_us(1)
        finally:
            if irq_state is not None:
                machine.enable_irq(irq_state)

        return decode_signed_24bit(u24)

    def read_trimmed_raw(self, samples=5):
        vals = []
        for _ in range(samples):
            v = self.read_raw_once()
            if v is not None:
                vals.append(v)
        return trimmed_mean(vals)

    def tare(self, samples=15):
        """Tru bi ve 0g khi mam phan loai dang trong."""
        self.power_cycle_reset()
        self.read_raw_once()  # Bo mau dau sau reset
        avg = self.read_trimmed_raw(samples)
        if avg is None:
            return False
        self.offset = avg
        return True

    def calibrate(self, known_grams, samples=15, save=True):
        """Hieu chuan SCALE bang vat mau (gram); tu giu dau neu S+/S- dau nguoc."""
        if not known_grams or abs(known_grams) < 0.1:
            raise ValueError("Khoi luong mau phai khac 0")
        avg = self.read_trimmed_raw(samples)
        if avg is None:
            return None
        delta = avg - self.offset
        if abs(delta) < 50.0:
            return None
        self.scale = delta / float(known_grams)
        self.calibrated = True
        if save:
            try:
                self.save_calib()
            except OSError:
                pass
        return self.scale

    def read_grams(self, samples=3, clamp_zero=True):
        """Doc khoi luong (gram). Tra ve None neu HX711 khong phan hoi."""
        avg = self.read_trimmed_raw(samples)
        if avg is None:
            return None
        delta = avg - self.offset
        grams = delta / self.scale
        if clamp_zero and grams < 0.0:
            grams = 0.0
        return round(grams, 1)
