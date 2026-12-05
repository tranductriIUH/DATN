"""Bo dieu phoi trang thai man hinh + cam bien PIR HC-SR501 (ESP32 + Pico 2 W).

Chan PIR mac dinh:
  - ESP32 (test)                     : GPIO21 (khong trung TFT, HX711, MPR121)
  - Pico 2 W (MainBoard SmartBinIoT) : GP11   (Pin 15, PIR_IN trong SmartBinIoT_SCH.pdf)

Luong hoat dong (non-blocking, goi flow.step(...) trong vong lap chinh):
  1. Boot: hien Phase 1 (5s) -> Phase 2 (Logo IUH + FET IUH).
  2. Idle: sau 10s khong co nguoi -> hien lai Phase 1 (5s) -> ve Phase 2 -> cu 15s lap lai.
  3. PIR phat hien nguoi -> ST_LID_OPEN ("NAP DANG MO / VUI LONG BO RAC VAO").
  4. Co rac tren mam phan loai -> ST_WASTE (loai rac + khoi luong HX711).
  5. Het rac & het PIR timeout -> ST_COUNTDOWN (dem nguoc 8..1 giay; neu co nguoi lai -> huy dem nguoc).
  6. Het 8 giay -> ST_LID_CLOSING ("NAP DANG DONG", 2s) -> ve ST_IDLE (Phase 2 Logo IUH + FET).
"""

import sys
import time

try:
    from machine import Pin
except ImportError:
    Pin = None

ST_BOOT_PHASE1 = "boot_phase1"
ST_IDLE = "idle"
ST_LID_OPEN = "lid_open"
ST_WASTE = "waste"
ST_COUNTDOWN = "countdown"
ST_LID_CLOSING = "lid_closing"


def default_pir_pin():
    """Tra ve chan PIR HC-SR501 mac dinh theo nen tang."""
    if sys.platform == "esp32":
        return 21
    return 11


def _ticks_ms():
    return time.ticks_ms() if hasattr(time, "ticks_ms") else int(time.monotonic() * 1000)


def _ticks_diff(a, b):
    return time.ticks_diff(a, b) if hasattr(time, "ticks_diff") else (a - b)


class PIRSensor:
    """Doc cam bien PIR HC-SR501 co loc nhieu (confirm_ms) va theo doi thoi gian mat tin hieu."""

    def __init__(self, pin_num=None, confirm_ms=200, pin_factory=None):
        self.pin_num = default_pir_pin() if pin_num is None else pin_num
        self.confirm_ms = int(confirm_ms)
        make_pin = pin_factory or Pin
        if make_pin is None:
            raise RuntimeError("Can chay tren MicroPython hoac truyen pin_factory")
        self.pin = make_pin(self.pin_num, make_pin.IN)
        self._high_since = None
        self._last_high = None

    def read_raw(self):
        return 1 if self.pin.value() else 0

    def is_detected(self, now_ms=None):
        """Tra ve True neu PIR o muc HIGH on dinh it nhat confirm_ms."""
        now = _ticks_ms() if now_ms is None else now_ms
        raw = self.read_raw()
        if raw:
            self._last_high = now
            if self._high_since is None:
                self._high_since = now
            return _ticks_diff(now, self._high_since) >= self.confirm_ms
        self._high_since = None
        return False


class SmartBinFlow:
    """May trang thai lien ket PIR + MPR121 + HX711 + man hinh TFT 2.8"."""

    def __init__(
        self,
        screen,
        pir=None,
        scale=None,
        boot_phase1_ms=5000,
        idle_first_intro_ms=10000,
        idle_repeat_intro_ms=15000,
        idle_intro_duration_ms=5000,
        pir_timeout_ms=2000,
        close_countdown_s=8,
        closing_duration_ms=2000,
        on_lid_open=None,
        on_lid_close=None,
        now_ms=None,
    ):
        self.screen = screen
        self.pir = pir
        self.scale = scale

        self.boot_phase1_ms = int(boot_phase1_ms)
        self.idle_first_intro_ms = int(idle_first_intro_ms)
        self.idle_repeat_intro_ms = int(idle_repeat_intro_ms)
        self.idle_intro_duration_ms = int(idle_intro_duration_ms)
        self.pir_timeout_ms = int(pir_timeout_ms)
        self.close_countdown_s = int(close_countdown_s)
        self.closing_duration_ms = int(closing_duration_ms)
        # PLACEHOLDER(Pico2W): truyen ham dieu khien nap that (BTS7960 DC motor / servo) vao on_lid_open & on_lid_close
        self.on_lid_open = on_lid_open
        self.on_lid_close = on_lid_close

        now = _ticks_ms() if now_ms is None else now_ms
        self.state = ST_BOOT_PHASE1
        self._state_since = now
        self._last_activity_ms = now
        self._idle_showing_p1 = False
        self._idle_next_p1_ms = now + self.idle_first_intro_ms
        self._idle_p1_since = now
        self._lid_is_open = False

        # Bat dau ngay o Phase 1 (boot lan dau giu 5 giay)
        self.screen.show_phase1()

    def _enter_idle(self, now):
        self.state = ST_IDLE
        self._state_since = now
        self._idle_showing_p1 = False
        self._idle_next_p1_ms = now + self.idle_first_intro_ms
        self.screen.show_idle()

    def _enter_lid_open(self, now):
        self.state = ST_LID_OPEN
        self._state_since = now
        self._last_activity_ms = now
        if not self._lid_is_open:
            self._lid_is_open = True
            if self.on_lid_open is not None:
                self.on_lid_open()
        self.screen.show_lid_open()

    def _enter_waste(self, now, waste_label, weight_g):
        self.state = ST_WASTE
        self._state_since = now
        self._last_activity_ms = now
        if not self._lid_is_open:
            self._lid_is_open = True
            if self.on_lid_open is not None:
                self.on_lid_open()
        self.screen.show_waste(waste_label, weight_g)

    def _enter_countdown(self, now):
        self.state = ST_COUNTDOWN
        self._state_since = now
        self.screen.show_closing_countdown(self.close_countdown_s)

    def _enter_lid_closing(self, now):
        self.state = ST_LID_CLOSING
        self._state_since = now
        if self._lid_is_open:
            self._lid_is_open = False
            if self.on_lid_close is not None:
                self.on_lid_close()
        self.screen.show_lid_closing()

    def _read_weight(self, weight_g, weight_samples):
        if weight_g is not None:
            return weight_g
        if self.scale is None:
            return None
        try:
            return self.scale.read_grams(samples=weight_samples)
        except Exception:
            return None

    def step(
        self,
        waste_label="trong",
        weight_g=None,
        pir_active=None,
        wifi_ok=None,
        battery_pct=None,
        battery_v=None,
        weight_samples=3,
        now_ms=None,
    ):
        """Cap nhat 1 chu ky he thong; goi lien tuc trong vong lap chinh."""
        now = _ticks_ms() if now_ms is None else now_ms
        self.screen.update_status(wifi_ok=wifi_ok, battery_pct=battery_pct, battery_v=battery_v)

        if pir_active is None:
            pir_active = self.pir.is_detected(now_ms=now) if self.pir is not None else False
        else:
            pir_active = bool(pir_active)

        has_waste = bool(waste_label and waste_label != "trong")

        # 1. Boot Phase 1 (5s), nhung neu co nguoi / co rac thi phan hoi ngay
        if self.state == ST_BOOT_PHASE1:
            if has_waste:
                self._enter_waste(now, waste_label, self._read_weight(weight_g, weight_samples))
            elif pir_active:
                self._enter_lid_open(now)
            elif _ticks_diff(now, self._state_since) >= self.boot_phase1_ms:
                self._enter_idle(now)
            return self.state

        # 2. Idle: mac dinh Phase 2 (Logo IUH + FET), xen ke Phase 1 sau 10s roi moi 15s (hien 5s)
        if self.state == ST_IDLE:
            if has_waste:
                self._enter_waste(now, waste_label, self._read_weight(weight_g, weight_samples))
                return self.state
            if pir_active:
                self._enter_lid_open(now)
                return self.state

            if not self._idle_showing_p1:
                if _ticks_diff(now, self._idle_next_p1_ms) >= 0:
                    self._idle_showing_p1 = True
                    self._idle_p1_since = now
                    self.screen.show_phase1()
            else:
                if _ticks_diff(now, self._idle_p1_since) >= self.idle_intro_duration_ms:
                    self._idle_showing_p1 = False
                    self._idle_next_p1_ms = now + self.idle_repeat_intro_ms
                    self.screen.show_idle()
            return self.state

        # 3. Nap dang mo (PIR phat hien nguoi)
        if self.state == ST_LID_OPEN:
            if has_waste:
                self._enter_waste(now, waste_label, self._read_weight(weight_g, weight_samples))
                return self.state
            if pir_active:
                self._last_activity_ms = now
                self.screen.show_lid_open()
            elif _ticks_diff(now, self._last_activity_ms) >= self.pir_timeout_ms:
                self._enter_countdown(now)
            return self.state

        # 4. Dang phan loai & can rac tren mam
        if self.state == ST_WASTE:
            if has_waste:
                self._last_activity_ms = now
                self.screen.show_waste(waste_label, self._read_weight(weight_g, weight_samples))
                return self.state
            if pir_active:
                # Nguoi van con dung truoc thung sau khi phan loai -> giu mo nap
                self._enter_lid_open(now)
                return self.state
            if _ticks_diff(now, self._last_activity_ms) >= self.pir_timeout_ms:
                self._enter_countdown(now)
            return self.state

        # 5. Dem nguoc 8 giay truoc khi dong nap
        if self.state == ST_COUNTDOWN:
            if has_waste:
                self._enter_waste(now, waste_label, self._read_weight(weight_g, weight_samples))
                return self.state
            if pir_active:
                self._enter_lid_open(now)
                return self.state

            elapsed_ms = _ticks_diff(now, self._state_since)
            total_ms = self.close_countdown_s * 1000
            if elapsed_ms >= total_ms:
                self._enter_lid_closing(now)
            else:
                rem_s = (total_ms - elapsed_ms + 999) // 1000
                self.screen.show_closing_countdown(rem_s)
            return self.state

        # 6. Nap dang dong (2s) -> quay lai Phase 2 (Logo IUH + FET)
        if self.state == ST_LID_CLOSING:
            if _ticks_diff(now, self._state_since) >= self.closing_duration_ms:
                self._enter_idle(now)
            return self.state

        return self.state
