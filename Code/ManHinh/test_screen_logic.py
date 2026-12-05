"""Unit test chay tren PC (CPython) kiem tra driver TFT, HX711, Pin 3S, Logo, UI va luong PIR."""

import sys

import bin_flow
import hx711_scale
import ili9341
import screen_ui


class FakeDisplay:
    """Gia lap man hinh ILI9341 320x240 bang framebuffer RGB565 trong RAM de test."""

    def __init__(self, width=320, height=240):
        self.width = width
        self.height = height
        self.fb = bytearray(width * height * 2)
        self.ops = []

    def set_rotation(self, rotation):
        self.ops.append(("rot", rotation))

    def fill_rect(self, x, y, w, h, color):
        self.ops.append(("fill_rect", x, y, w, h))
        hi, lo = (color >> 8) & 0xFF, color & 0xFF
        for py in range(max(0, y), min(self.height, y + h)):
            base = py * self.width * 2
            for px in range(max(0, x), min(self.width, x + w)):
                idx = base + px * 2
                self.fb[idx] = hi
                self.fb[idx + 1] = lo

    def fill(self, color):
        self.fill_rect(0, 0, self.width, self.height, color)

    def hline(self, x, y, w, color):
        self.fill_rect(x, y, w, 1, color)

    def vline(self, x, y, h, color):
        self.fill_rect(x, y, 1, h, color)

    def rect(self, x, y, w, h, color, thickness=1):
        self.fill_rect(x, y, w, thickness, color)
        self.fill_rect(x, y + h - thickness, w, thickness, color)
        self.fill_rect(x, y, thickness, h, color)
        self.fill_rect(x + w - thickness, y, thickness, h, color)

    def blit_buffer(self, x, y, w, h, data):
        self.ops.append(("blit", x, y, w, h))
        assert len(data) == w * h * 2, "Sai kich thuoc buffer blit"
        for ry in range(h):
            py = y + ry
            if not (0 <= py < self.height):
                continue
            for rx in range(w):
                px = x + rx
                if 0 <= px < self.width:
                    src = (ry * w + rx) * 2
                    dst = (py * self.width + px) * 2
                    self.fb[dst] = data[src]
                    self.fb[dst + 1] = data[src + 1]

    def draw_rle_palette(self, x, y, asset):
        w, h, palette, rle = asset
        self.ops.append(("rle", x, y, w, h))
        pixels = []
        for b in rle:
            c = palette[b >> 4]
            run = (b & 0x0F) + 1
            pixels.extend([c] * run)
        assert len(pixels) == w * h, "Logo RLE khong khop w*h"
        buf = bytearray(w * h * 2)
        for i, c in enumerate(pixels):
            buf[2 * i] = (c >> 8) & 0xFF
            buf[2 * i + 1] = c & 0xFF
        self.blit_buffer(x, y, w, h, buf)


class FakePin:
    IN = 0
    OUT = 1

    def __init__(self, num, mode, bits=None):
        self.num = num
        self.mode = mode
        self._val = 0
        self._bits = list(bits) if bits is not None else []
        self._idx = 0

    def value(self, v=None):
        if v is None:
            if self._idx < len(self._bits):
                out = self._bits[self._idx]
                self._idx += 1
                return out
            return self._val
        self._val = v


def test_default_pins():
    orig = sys.platform
    try:
        sys.platform = "rp2"
        p_disp = ili9341.default_display_pins()
        assert p_disp["spi_id"] == 0
        assert (p_disp["sck"], p_disp["mosi"], p_disp["miso"], p_disp["cs"]) == (18, 19, 16, 17)
        assert (p_disp["rst"], p_disp["dc"], p_disp["bl"], p_disp["bl_active_low"]) == (21, 22, 20, True)
        assert hx711_scale.default_hx711_pins() == (26, 27)
        assert screen_ui.default_battery_pin() == 28
        assert bin_flow.default_pir_pin() == 11

        sys.platform = "esp32"
        e_disp = ili9341.default_display_pins()
        assert e_disp["bl_active_low"] is False
        used = {
            e_disp["sck"], e_disp["mosi"], e_disp["miso"],
            e_disp["cs"], e_disp["rst"], e_disp["dc"], e_disp["bl"],
            *hx711_scale.default_hx711_pins(),
            screen_ui.default_battery_pin(),
            bin_flow.default_pir_pin(),
        }
        assert len(used) == 11, "Trung chan tren ESP32"
        assert used.isdisjoint({18, 19, 4}), "Trung chan MPR121 tren ESP32"
    finally:
        sys.platform = orig


def test_battery_curve():
    assert screen_ui.battery_3s_voltage_to_pct(8.8) == 0
    assert screen_ui.battery_3s_voltage_to_pct(9.0) == 0
    assert screen_ui.battery_3s_voltage_to_pct(11.1) == 45
    assert screen_ui.battery_3s_voltage_to_pct(12.6) == 100
    assert screen_ui.battery_3s_voltage_to_pct(None) is None


def test_hx711_math():
    assert hx711_scale.decode_signed_24bit(0x7FFFFF) == 8388607
    assert hx711_scale.decode_signed_24bit(0x800000) == -8388608
    assert hx711_scale.trimmed_mean([100, 102, 101, 9999, 103]) == 102.0

    raw = 100000
    bits = [0] + [(raw >> (23 - i)) & 1 for i in range(24)]
    dout = FakePin(16, FakePin.IN, bits=bits)
    sck = FakePin(17, FakePin.OUT)
    scale = hx711_scale.HX711Scale(
        dout_pin=16, sck_pin=17, calib_path="__no_file__.json",
        pin_factory=type("PF", (), {"IN": 0, "OUT": 1, "__new__": lambda cls, n, m: dout if m == 0 else sck}),
    )
    assert scale.read_raw_once() == 100000


def test_flow_idle_and_pir_lifecycle():
    disp = FakeDisplay()
    ui = screen_ui.SmartBinScreen(display=disp)
    events = []

    flow = bin_flow.SmartBinFlow(
        screen=ui,
        on_lid_open=lambda: events.append("open"),
        on_lid_close=lambda: events.append("close"),
        now_ms=0,
    )
    # 1. Boot Phase 1 (5s) -> Phase 2 (Logo IUH + FET)
    assert flow.state == bin_flow.ST_BOOT_PHASE1
    assert ui._view_mode == "phase1"
    flow.step(pir_active=False, wifi_ok=True, battery_pct=85, now_ms=4999)
    assert ui._view_mode == "phase1"
    flow.step(pir_active=False, wifi_ok=True, battery_pct=85, now_ms=5000)
    assert flow.state == bin_flow.ST_IDLE
    assert ui._view_mode == "idle"

    # 2. Idle: sau 10s (t=15000) quay lai Phase 1 trong 5s (den t=20000), sau do 15s (t=35000) lap lai
    flow.step(pir_active=False, wifi_ok=True, battery_pct=85, now_ms=14999)
    assert ui._view_mode == "idle"
    flow.step(pir_active=False, wifi_ok=True, battery_pct=85, now_ms=15000)
    assert ui._view_mode == "phase1"
    flow.step(pir_active=False, wifi_ok=True, battery_pct=85, now_ms=20000)
    assert ui._view_mode == "idle"
    flow.step(pir_active=False, wifi_ok=True, battery_pct=85, now_ms=34999)
    assert ui._view_mode == "idle"
    flow.step(pir_active=False, wifi_ok=True, battery_pct=85, now_ms=35000)
    assert ui._view_mode == "phase1"

    # 3. PIR phat hien nguoi -> mo nap ngay lap tuc
    flow.step(pir_active=True, wifi_ok=True, battery_pct=85, now_ms=36000)
    assert flow.state == bin_flow.ST_LID_OPEN
    assert ui._view_mode == "lid_open"
    assert events == ["open"]

    # 4. Bo rac vao mam -> chuyen sang hien loai rac + can nang
    flow.step(waste_label="huu_co", weight_g=145.6, pir_active=True, wifi_ok=True, battery_pct=85, now_ms=37000)
    assert flow.state == bin_flow.ST_WASTE
    assert ui._view_mode == "waste"

    # 5. Xong phan loai (khay trong) & nguoi roi di (PIR=0 qua pir_timeout 2s) -> dem nguoc 8s
    flow.step(waste_label="trong", pir_active=False, wifi_ok=True, battery_pct=85, now_ms=38000)
    assert flow.state == bin_flow.ST_WASTE  # Chua het 2s timeout
    flow.step(waste_label="trong", pir_active=False, wifi_ok=True, battery_pct=85, now_ms=39000)
    assert flow.state == bin_flow.ST_COUNTDOWN
    assert ui._view_mode == "countdown"
    assert ui._countdown_val == 8

    # Dem giam xuong 5 giay, roi co nguoi den -> huy dem nguoc, quay lai lid_open
    flow.step(waste_label="trong", pir_active=False, wifi_ok=True, battery_pct=85, now_ms=42100)
    assert ui._countdown_val == 5
    flow.step(waste_label="trong", pir_active=True, wifi_ok=True, battery_pct=85, now_ms=42500)
    assert flow.state == bin_flow.ST_LID_OPEN
    assert ui._view_mode == "lid_open"

    # Nguoi roi di -> het PIR timeout (2s) -> dem nguoc du 8s -> nap dang dong (2s) -> ve Phase 2 (Logo)
    flow.step(waste_label="trong", pir_active=False, wifi_ok=True, battery_pct=85, now_ms=44500)
    assert flow.state == bin_flow.ST_COUNTDOWN
    assert ui._countdown_val == 8
    flow.step(waste_label="trong", pir_active=False, wifi_ok=True, battery_pct=85, now_ms=52500)
    assert flow.state == bin_flow.ST_LID_CLOSING
    assert ui._view_mode == "lid_closing"
    assert events == ["open", "close"]
    flow.step(waste_label="trong", pir_active=False, wifi_ok=True, battery_pct=85, now_ms=54500)
    assert flow.state == bin_flow.ST_IDLE
    assert ui._view_mode == "idle"


if __name__ == "__main__":
    test_default_pins()
    test_battery_curve()
    test_hx711_math()
    test_flow_idle_and_pir_lifecycle()
    print("ALL_SCREEN_CHECKS_PASSED")
