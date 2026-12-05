"""Bo test tich hop tren PC (CPython) kiem chung toan bo luong SmartBin Pico 2 W.

Kiem tra:
  1. Boot self-test 12s (HX711/MPR121 tare truoc -> mo nap -> gat mam J2 -> quay DC 25% -> HC-SR04 -> dong lai)
     + Boot Intro TFT (Phase 1 5s -> Phase 2) + MQTT placeholder (connecting -> disconnected).
  2. Idle Power Saving Mode (tat PWM servo, DC, HX711, MPR121) + chu ky man hinh Idle.
  3. PIR mo nap -> MPR121 giu 2s (va fallback da so 5s) + HX711 can -> luu cache [100, 200, 500]g
     -> xoay DC + RFID dung ngan -> dung -> gat mam J2 1.8s -> nang mam.
  4. Timeout 3s sau bo rac -> dem nguoc 6s -> huy dong nap giua chung & mo lai lien khi PIR=1.
  5. Lockdown Mode: khoa PIR, gat mam J2, xoay RFID + quet HC-SR04 3 ngan (cao 30cm),
     hien 3 ngan tren TFT 4s, tat lai PWM; lan 2 giong lan 1 (+-3%, +-5g) -> chuyen 10p;
     co rac moi -> reset ve 1p30s; HC-SR04 tut ve 0% -> tu reset tong kg ngan do ve 0.
"""

import os
import sys
import unittest

BASE = os.path.dirname(os.path.abspath(__file__))
for sub in (
    "SystemFlow",
    "ManHinh",
    "MPR121",
    "RFID PN532",
    "HX711",
    "HCSR501",
    "HCSR04",
    "ServoPCA9685",
    "DCMotorBTS7960",
    "Battery",
    "MQTT",
):
    p = os.path.join(BASE, sub)
    if p not in sys.path:
        sys.path.insert(0, p)

from battery_monitor import BAT_4S_DIV_RATIO, BatteryMonitor4S, battery_4s_voltage_to_pct
from boot_selftest import BootSelfTest
from dc_motor import DCMotorBTS7960
from hx711_sensor import HX711Sensor
from lockdown_flow import LockdownFlow
from main_flow import ST_CLASSIFYING, ST_COUNTDOWN, ST_IDLE, ST_LID_CLOSING, ST_LID_OPEN, SmartBinMainFlow
from mqtt_placeholder import MQTTPlaceholder
from pir_sensor import PIRSensor
from screen_ui import SmartBinScreen
from servo_controller import ServoController
from test_screen_logic import FakeDisplay
from ultrasonic_sensor import UltrasonicSensor, distance_to_fill_pct
from waste_cache import WasteCache


class PinFactory:
    IN = 0
    OUT = 1

    def __init__(self, mapping=None):
        self.pins = dict(mapping) if mapping else {}

    def __call__(self, num, mode):
        if num not in self.pins:
            self.pins[num] = FakePinObj(num, mode)
        return self.pins[num]


class FakeClock:
    def __init__(self, start_ms=0):
        self.t = int(start_ms)

    def now(self):
        return self.t

    def sleep(self, ms):
        self.t += int(ms)

    def advance(self, ms):
        self.t += int(ms)


class FakePCA9685I2C:
    def __init__(self, addr=0x40):
        self.addr = addr
        self.writes = []
        self.released = []

    def scan(self):
        return [self.addr]

    def writeto_mem(self, addr, reg, data):
        assert addr == self.addr
        self.writes.append((reg, bytes(data)))
        if reg >= 0x06 and data == b"\x00\x00\x00\x00":
            self.released.append((reg - 0x06) // 4)


class FakePWM:
    def __init__(self, pin_num, freq):
        self.pin_num = pin_num
        self.freq = freq
        self.duty = 0
        self.history = []

    def duty_u16(self, v):
        self.duty = v
        self.history.append(v)


class FakePinObj:
    IN = 0
    OUT = 1
    IRQ_RISING = 1
    IRQ_FALLING = 2

    def __init__(self, num, mode):
        self.num = num
        self.mode = mode
        self._val = 0
        self.irq_handler = None

    def value(self, v=None):
        if v is None:
            return self._val
        self._val = int(v)

    def set_ext(self, v):
        self._val = int(v)
        if self.irq_handler is not None:
            self.irq_handler(self)

    def irq(self, trigger=0, handler=None):
        self.irq_handler = handler


class FakeHX711:
    def __init__(self):
        self.weight_g = 0.0
        self.sleeping = False
        self.tare_calls = 0

    def self_test(self):
        return True, "OK"

    def tare(self, samples=10):
        self.tare_calls += 1
        return True

    def sleep(self):
        self.sleeping = True

    def wake(self):
        self.sleeping = False

    def read_grams(self, samples=3):
        return self.weight_g


class FakeMPR121:
    def __init__(self):
        self.label = "trong"
        self.sleeping = False
        self.tare_calls = 0

    def tare(self, samples=10):
        self.tare_calls += 1
        return [20.0] * 12

    def sleep(self):
        self.sleeping = True

    def wake(self):
        self.sleeping = False

    def classify(self, samples=4, track_empty=True):
        return {"label": self.label}


class FakeRFID:
    class _Reader:
        firmware = (0x32, 1, 6, 7)

        def init(self):
            return self.firmware

    def __init__(self, sequence):
        self.reader = self._Reader()
        self.sequence = list(sequence)
        self.idx = 0

    def detect(self):
        if not self.sequence:
            return None
        slot = self.sequence[self.idx % len(self.sequence)]
        self.idx += 1
        if slot is None:
            return None
        uid_map = {"organic": "CA:FB:C1:5B", "plastic": "B4:F5:F3:3C", "metal": "3E:29:F4:3C"}
        return {"uid": uid_map[slot], "slot": slot, "known": True}


class FakeUltrasonic:
    def __init__(self, fill_by_call):
        self.fill_by_call = list(fill_by_call)
        self.idx = 0

    def self_test(self):
        return True, "OK (35.0 cm)"

    def read_fill_pct(self, samples=5):
        pct = self.fill_by_call[min(self.idx, len(self.fill_by_call) - 1)]
        self.idx += 1
        return pct, 45.0 - (pct / 100.0) * 30.0


class FakeBattery4S:
    def read(self):
        return 75, 15.6


class TestSmartBinFullSystem(unittest.TestCase):
    def _build_rig(self, rfid_seq=None, us_fills=None):
        clk = FakeClock(0)
        disp = FakeDisplay()
        screen = SmartBinScreen(display=disp, battery_monitor=FakeBattery4S())
        pca_i2c = FakePCA9685I2C()
        servos = ServoController(i2c=pca_i2c, step_us=250, step_delay_ms=0, j3_enabled=False)

        pwms = {}

        def pwm_factory(pin_num, freq):
            pwms[pin_num] = FakePWM(pin_num, freq)
            return pwms[pin_num]

        motor = DCMotorBTS7960(default_speed_pct=25, pwm_factory=pwm_factory)
        hx = FakeHX711()

        pir_pin = FakePinObj(11, FakePinObj.IN)
        pir = PIRSensor(pin_num=11, confirm_ms=100, use_irq=True, pin_factory=PinFactory({11: pir_pin}), clock_ms=clk.now)

        mpr = FakeMPR121()
        rfid = FakeRFID(rfid_seq or ["organic", "plastic", "metal"])
        us = FakeUltrasonic(us_fills or [20.0, 40.0, 10.0])
        mqtt = MQTTPlaceholder(anim_interval_ms=300)
        cache = WasteCache()

        boot = BootSelfTest(
            screen, servos, motor, hx, pir, us, mpr, rfid, mqtt,
            clock_ms=clk.now, sleep_ms=clk.sleep,
        )
        lockdown = LockdownFlow(
            screen, servos, motor, rfid, us, pir, cache, mqtt,
            clock_ms=clk.now, sleep_ms=clk.sleep,
        )
        flow = SmartBinMainFlow(
            screen, servos, motor, hx, pir, mpr, rfid, cache, mqtt, lockdown,
            clock_ms=clk.now, sleep_ms=clk.sleep,
        )
        return {
            "clk": clk, "screen": screen, "servos": servos, "pca_i2c": pca_i2c,
            "motor": motor, "pwms": pwms, "hx": hx, "pir": pir, "pir_pin": pir_pin,
            "mpr": mpr, "rfid": rfid, "us": us, "mqtt": mqtt, "cache": cache,
            "boot": boot, "lockdown": lockdown, "flow": flow,
        }

    def test_battery_4s_and_ultrasonic_30cm(self):
        self.assertAlmostEqual(BAT_4S_DIV_RATIO, 147.0 / 27.0, places=5)
        self.assertEqual(battery_4s_voltage_to_pct(11.5), 0)
        self.assertEqual(battery_4s_voltage_to_pct(12.0), 0)
        self.assertEqual(battery_4s_voltage_to_pct(14.8), 45)
        self.assertEqual(battery_4s_voltage_to_pct(16.8), 100)

        class FakeADC:
            def read_u16(self):
                # 14.8V -> Vadc = 14.8 / (147/27) = 2.718367V
                return int((14.8 / BAT_4S_DIV_RATIO) / 3.3 * 65535)

        bm = BatteryMonitor4S(adc_factory=lambda pin: FakeADC())
        pct, v = bm.read()
        self.assertEqual(pct, 45)
        self.assertAlmostEqual(v, 14.8, delta=0.05)

        self.assertEqual(distance_to_fill_pct(45.0, 45.0, 30.0), 0.0)
        self.assertEqual(distance_to_fill_pct(30.0, 45.0, 30.0), 50.0)
        self.assertEqual(distance_to_fill_pct(15.0, 45.0, 30.0), 100.0)

        # 30 cm -> t_us = 30 * 2 / 0.0343 = 1749 us -> 50% cua thung 30cm
        us = UltrasonicSensor(
            dist_empty_cm=45.0, bin_height_cm=30.0, sample_gap_ms=0,
            pin_factory=PinFactory(), pulse_fn=lambda p, lvl, to: 1749,
        )
        pct, cm = us.read_fill_pct(samples=3)
        self.assertAlmostEqual(cm, 30.0, delta=0.2)
        self.assertAlmostEqual(pct, 50.0, delta=1.0)

        # Kiem tra mac dinh J3 da tat hoan toan (khong gui bat ky xung nao toi CH15)
        pca_no_j3 = FakePCA9685I2C()
        sv_no_j3 = ServoController(i2c=pca_no_j3, step_us=250, step_delay_ms=0)
        self.assertFalse(sv_no_j3.j3_enabled)
        pca_no_j3.writes.clear()
        sv_no_j3.home_all()
        sv_no_j3.open_lid()
        sv_no_j3.tray_dump()
        sv_no_j3.tray_home()
        sv_no_j3.close_lid()
        sv_no_j3.sleep()
        chs_used = {(reg - 0x06) // 4 for reg, _ in pca_no_j3.writes if reg >= 0x06}
        self.assertEqual(chs_used, {13, 14})

        # Kiem tra khoa lien dong an toan J3 <-> J2 khi bat lai j3_enabled=True:
        #   tray_dump(): phai rut chot J3 (ch=2) XONG truoc khi gat mam J2 (ch=1)
        #   tray_home(): phai nang mam J2 (ch=1) XONG truoc khi khoa chot J3 (ch=2)
        pca = FakePCA9685I2C()
        sv = ServoController(i2c=pca, step_us=250, step_delay_ms=0, j3_enabled=True)
        self.assertEqual((sv.lid_ch, sv.tray_ch, sv.j3_ch), (13, 14, 15))
        self.assertEqual((sv.lid_close_us, sv.lid_open_us), (1944, 500))
        self.assertEqual((sv.tray_home_us, sv.tray_dump_us), (1611, 500))
        self.assertEqual((sv.j3_lock_us, sv.j3_unlock_us), (1000, 500))
        sv.open_lid()
        self.assertEqual(sv._cur[sv.lid_ch], 500)
        sv.close_lid()
        self.assertEqual(sv._cur[sv.lid_ch], 1944)
        pca.writes.clear()
        sv.tray_dump()
        self.assertEqual(sv._cur[sv.j3_ch], 500)
        self.assertEqual(sv._cur[sv.tray_ch], 500)
        chs_dump = [(reg - 0x06) // 4 for reg, _ in pca.writes if reg >= 0x06]
        self.assertTrue(chs_dump)
        self.assertLess(max(i for i, c in enumerate(chs_dump) if c == sv.j3_ch),
                        min(i for i, c in enumerate(chs_dump) if c == sv.tray_ch))
        self.assertFalse(sv.latch_locked)

        pca.writes.clear()
        sv.tray_home()
        self.assertEqual(sv._cur[sv.tray_ch], 1611)
        self.assertEqual(sv._cur[sv.j3_ch], 1000)
        chs_home = [(reg - 0x06) // 4 for reg, _ in pca.writes if reg >= 0x06]
        self.assertLess(max(i for i, c in enumerate(chs_home) if c == sv.tray_ch),
                        min(i for i, c in enumerate(chs_home) if c == sv.j3_ch))
        self.assertTrue(sv.latch_locked)

        pca.released.clear()
        sv.sleep()
        self.assertIn(sv.j3_ch, pca.released)

        # Kiem tra HX711Sensor sleep/wake va doc bit 24-bit
        raw_val = 50000
        bits = [0] + [(raw_val >> (23 - i)) & 1 for i in range(24)]

        class BitPin(FakePinObj):
            def __init__(self, num, mode, seq):
                super().__init__(num, mode)
                self._seq = list(seq)
                self._p = 0

            def value(self, v=None):
                if v is None and self._p < len(self._seq):
                    out = self._seq[self._p]
                    self._p += 1
                    return out
                return super().value(v)

        dout = BitPin(26, 0, bits)
        sck = FakePinObj(27, 1)
        hx = HX711Sensor(calib_path="__missing__.json", pin_factory=PinFactory({26: dout, 27: sck}))
        self.assertEqual(hx.read_raw_once(), raw_val)
        hx.sleep()
        self.assertTrue(hx.sleeping)
        self.assertEqual(sck.value(), 1)

    def test_boot_selftest_12s_and_mqtt_placeholder(self):
        r = self._build_rig()
        res = r["boot"].run()

        self.assertTrue(res["hx711"][0])
        self.assertTrue(res["pir"][0])
        self.assertTrue(res["ultrasonic"][0])
        self.assertTrue(res["servos"][0])
        self.assertTrue(res["rfid"][0])
        # Boot giu nap 12s + hoat anh MQTT 2.5s -> >= 14.5s
        self.assertGreaterEqual(r["clk"].now(), 14500)
        # Sau boot: motor da dung, mam da ve ngang, nap da dong, MQTT o trang thai disconnected
        self.assertFalse(r["motor"].running)
        self.assertFalse(r["servos"].tray_is_dumped)
        self.assertFalse(r["servos"].lid_is_open)
        self.assertEqual(r["mqtt"].state, "disconnected")
        self.assertEqual(r["screen"]._mqtt_key, ("disconnected", 0))
        # Motor da quay voi toc do 25% (~16383/65535)
        self.assertIn(int(0.25 * 65535), r["pwms"][12].history)

    def test_main_flow_sort_cache_countdown_and_mid_close_interrupt(self):
        r = self._build_rig(rfid_seq=["organic", "plastic", "metal"])
        clk, flow = r["clk"], r["flow"]

        # 1. Idle -> Power Saving Mode bat san
        self.assertEqual(flow.state, ST_IDLE)
        self.assertTrue(flow.in_power_saving)
        self.assertTrue(r["hx"].sleeping)
        self.assertTrue(r["mpr"].sleeping)

        # 2. Nguoi den -> PIR=1 du confirm_ms -> mo nap & danh thuc cam bien
        r["pir_pin"].set_ext(1)
        flow.step()  # bat dau dem confirm_ms (100ms)
        clk.advance(120)
        flow.step()
        self.assertEqual(flow.state, ST_LID_OPEN)
        self.assertFalse(flow.in_power_saving)
        self.assertTrue(r["servos"].lid_is_open)

        # 3. Bo 3 dot rac vo_co: 100g, 200g, 500g (moi dot phai giu 2s tren MPR121)
        for weight in (100.0, 200.0, 500.0):
            r["mpr"].label = "vo_co"
            r["hx"].weight_g = weight
            flow.step()
            self.assertEqual(flow.state, ST_CLASSIFYING)
            clk.advance(1500)
            flow.step()
            # Chua du 2s -> van dang classifying, chua luu cache
            self.assertEqual(flow.state, ST_CLASSIFYING)
            clk.advance(600)  # tong 2.1s -> xac nhan -> xoay RFID 'plastic' -> gat mam -> ve ST_LID_OPEN
            flow.step()
            self.assertEqual(flow.state, ST_LID_OPEN)
            self.assertFalse(r["motor"].running)
            self.assertFalse(r["servos"].tray_is_dumped)
            r["mpr"].label = "trong"

        self.assertEqual(r["cache"].drops["vo_co"], [100.0, 200.0, 500.0])
        self.assertEqual(r["cache"].get_total_weight_g("vo_co"), 800.0)

        # Kiem tra neu HX711 timeout (None) o luot moi thi KHONG tai su dung 500g cua luot cu
        r["mpr"].label = "kim_loai"
        r["hx"].weight_g = None
        flow.step()
        clk.advance(2100)
        flow.step()
        r["mpr"].label = "trong"
        self.assertEqual(r["cache"].get_total_weight_g("kim_loai"), 0.0)

        # 4. Nguoi roi di -> cho 3s an toan -> dem nguoc 6s -> dong nap
        r["pir_pin"].set_ext(0)
        r["pir"].clear_latch()
        flow.step()  # cap nhat PIR=0
        clk.advance(2900)
        flow.step()
        self.assertEqual(flow.state, ST_LID_OPEN)  # chua het 3s
        clk.advance(200)
        flow.step()
        self.assertEqual(flow.state, ST_COUNTDOWN)
        self.assertEqual(r["screen"]._countdown_val, 6)

        clk.advance(6000)
        flow.step()
        self.assertEqual(flow.state, ST_LID_CLOSING)

        # 5. Gia lap nguoi dung vao NGANG LUC NAP DANG DONG -> huy dong & mo nap lai lien!
        orig_move = r["servos"].move_smooth
        calls = {"n": 0}

        def move_with_mid_pir(ch, target_us, abort_check=None, on_step=None):
            if ch == r["servos"].lid_ch and target_us == r["servos"].lid_close_us and calls["n"] == 0:
                calls["n"] += 1
                r["pir_pin"].set_ext(1)
                clk.advance(150)
                if abort_check and abort_check():
                    return False
            return orig_move(ch, target_us, abort_check=abort_check, on_step=on_step)

        r["servos"].move_smooth = move_with_mid_pir
        flow.step()
        self.assertEqual(flow.state, ST_LID_OPEN)
        self.assertTrue(r["servos"].lid_is_open)

        # 6. Nguoi roi di that su -> 3s -> 6s -> dong nap thanh cong -> ve ST_IDLE (Power Saving ON)
        r["pir_pin"].set_ext(0)
        r["pir"].clear_latch()
        flow.step()
        clk.advance(3100)
        flow.step()
        self.assertEqual(flow.state, ST_COUNTDOWN)
        clk.advance(6100)
        flow.step()
        self.assertEqual(flow.state, ST_LID_CLOSING)
        flow.step()
        self.assertEqual(flow.state, ST_IDLE)
        self.assertFalse(r["servos"].lid_is_open)
        self.assertTrue(flow.in_power_saving)

    def test_lockdown_90s_to_10min_new_waste_reset_and_empty_autoreset(self):
        # Lan 1: huu_co=20%, vo_co=40%, kim_loai=10%
        # Lan 2: huu_co=21%, vo_co=39%, kim_loai=11% (trong dung sai +-3% -> chuyen 10 phut!)
        # Lan 3 (sau bo rac moi + do thung vo_co): huu_co=20%, vo_co=0% (tut ve 0 -> auto-reset weight!), kim_loai=10%
        us_seq = [20.0, 40.0, 10.0, 21.0, 39.0, 11.0, 20.0, 0.0, 10.0]
        r = self._build_rig(rfid_seq=["organic", "plastic", "metal"], us_fills=us_seq)
        clk, flow, cache = r["clk"], r["flow"], r["cache"]

        cache.record_drop("vo_co", 100.0)
        cache.record_drop("vo_co", 200.0)
        cache.record_drop("vo_co", 500.0)
        self.assertEqual(cache.next_lockdown_interval_ms, 90_000)

        # Sau 89s -> chua lockdown
        clk.advance(89_000)
        flow.step()
        self.assertIsNone(cache.last_lockdown_snapshot)

        # Sau du 90s -> chay Lockdown lan 1
        # Gia lap PIR nhay len 1 trong luc Lockdown: phai bi bo qua vi pir.disable()!
        pir_disabled_during_lockdown = {"ok": False}
        orig_tray_dump = r["servos"].tray_dump

        def check_pir_disabled():
            r["pir_pin"].set_ext(1)
            pir_disabled_during_lockdown["ok"] = (not r["pir"].enabled) and (not r["pir"].is_detected())
            r["pir_pin"].set_ext(0)
            return orig_tray_dump()

        r["servos"].tray_dump = check_pir_disabled

        r["pca_i2c"].released.clear()
        clk.advance(1_000)
        flow.step()

        self.assertTrue(pir_disabled_during_lockdown["ok"])
        self.assertTrue(r["pir"].enabled)  # Mo lai PIR sau lockdown
        self.assertIn(r["servos"].tray_ch, r["pca_i2c"].released)  # Da tat lai PWM servo sau lockdown
        self.assertEqual(cache.get_bin_stats()["vo_co"]["weight_g"], 800.0)
        self.assertEqual(cache.get_bin_stats()["vo_co"]["fill_pct"], 40.0)
        self.assertEqual(cache.next_lockdown_interval_ms, 90_000)

        # 90s sau -> Lockdown lan 2 voi ket qua giong lan 1 (+-3%, +-5g) -> chuyen sang 10 phut (600s)!
        clk.advance(90_000)
        flow.step()
        self.assertEqual(cache.next_lockdown_interval_ms, 600_000)

        # Cho them 90s -> KHONG chay lockdown nua (phai doi 600s)
        calls_before = r["us"].idx
        clk.advance(90_000)
        flow.step()
        self.assertEqual(r["us"].idx, calls_before)

        # Co rac moi -> tu reset chu ky ve lai 1p30s (90_000ms)
        cache.record_drop("huu_co", 50.0)
        self.assertEqual(cache.next_lockdown_interval_ms, 90_000)

        # Chay Lockdown lan 3: vo_co tut tu 39% -> 0% -> tu dong reset tong kg vo_co ve 0g!
        flow._idle_since = clk.now()
        clk.advance(90_000)
        flow.step()
        self.assertEqual(cache.get_bin_stats()["vo_co"]["fill_pct"], 0.0)
        self.assertEqual(cache.get_bin_stats()["vo_co"]["weight_g"], 0.0)
        self.assertEqual(cache.drops["vo_co"], [])
        self.assertEqual(cache.get_bin_stats()["huu_co"]["weight_g"], 50.0)

    def test_mpr121_oscillating_5s_majority_vote_and_mqtt_icon_states(self):
        r = self._build_rig(rfid_seq=["organic", "plastic", "metal"])
        clk, flow = r["clk"], r["flow"]

        # Kiem tra 3 trang thai icon song MQTT tren TFT
        for st, step, expected in (
            ("disconnected", 0, ("disconnected", 0)),
            ("connecting", 0, ("connecting", 1)),
            ("connecting", 2, ("connecting", 3)),
            ("connected", 0, ("connected", 4)),
        ):
            r["screen"].draw_mqtt_icon(st, anim_step=step)
            self.assertEqual(r["screen"]._mqtt_key, expected)

        # Mo nap va gia lap MPR121 dao dong giua huu_co (nhieu hon) va vo_co -> sau 5s chon huu_co
        r["pir_pin"].set_ext(1)
        flow.step()
        clk.advance(120)
        flow.step()
        self.assertEqual(flow.state, ST_LID_OPEN)

        r["hx"].weight_g = 75.0
        pattern = ("huu_co", "huu_co", "vo_co", "huu_co", "vo_co", "huu_co")
        for idx, lbl in enumerate(pattern):
            r["mpr"].label = lbl
            flow.step()
            if idx < len(pattern) - 1:
                self.assertEqual(flow.state, ST_CLASSIFYING)
                clk.advance(1000)
        # Tai buoc cuoi (5000ms) -> tu chon da so 'huu_co', xa rac va ve ST_LID_OPEN
        self.assertEqual(flow.state, ST_LID_OPEN)
        self.assertEqual(r["cache"].get_total_weight_g("huu_co"), 75.0)
        self.assertEqual(r["cache"].get_total_weight_g("vo_co"), 0.0)


if __name__ == "__main__":
    unittest.main()
