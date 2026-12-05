"""Chuong trinh test man hinh TFT 2.8" + PIR HC-SR501 + HX711 (+ MPR121 tuy chon) tren ESP32 & Pico 2 W.

Copy cac file trong thu muc ManHinh vao ESP32:
  ili9341.py, logos_data.py, hx711_scale.py, screen_ui.py, bin_flow.py, test_esp32_screen.py
"""

import sys
import time

from bin_flow import PIRSensor, SmartBinFlow, default_pir_pin
from hx711_scale import HX711Scale, default_hx711_pins
from ili9341 import default_display_pins
from screen_ui import BatteryMonitor, SmartBinScreen, check_wifi_connected

try:
    from mpr121 import MPR121Classifier
except ImportError:
    MPR121Classifier = None


def _sleep_ms(ms):
    if hasattr(time, "sleep_ms"):
        time.sleep_ms(ms)
    else:
        time.sleep(ms / 1000.0)


def run_demo_cycle(screen, step_ms=1800):
    """Demo toan bo cac man hinh (Phase 1 -> Phase 2 -> PIR mo nap -> Rac + can -> Dem nguoc -> Dong nap)."""
    print("[DEMO] Phase 1: Gioi thieu + GVHD + Thanh vien")
    screen.update_status(wifi_ok=True, battery_pct=85)
    screen.show_phase1()
    _sleep_ms(step_ms)

    print("[DEMO] Phase 2: Logo IUH moi + Khoa FET IUH")
    screen.show_idle()
    _sleep_ms(step_ms)

    print("[DEMO] PIR phat hien nguoi -> Nap dang mo")
    screen.show_lid_open()
    _sleep_ms(step_ms)

    print("[DEMO] Rac huu co | 145.6 g")
    screen.show_waste("huu_co", 145.6)
    _sleep_ms(step_ms)

    print("[DEMO] Dem nguoc 8..1 giay (demo nhanh 3..1)")
    for s in (8, 7, 6, 3, 2, 1):
        screen.show_closing_countdown(s)
        _sleep_ms(500)

    print("[DEMO] Nap dang dong -> ve Phase 2")
    screen.show_lid_closing()
    _sleep_ms(1200)
    screen.show_idle()


def run_live_pir_flow(screen, scale, pir, use_mpr121=False, fake_bat=85):
    """Chay luong thuc te: Boot 2 phase -> Idle (10s/15s) -> PIR -> Rac/HX711 -> Dem nguoc 8s -> Dong nap."""
    sensor = None
    if use_mpr121:
        if MPR121Classifier is None:
            print("[ERR] Khong co mpr121.py tren bo.")
            return
        sensor = MPR121Classifier()

    flow = SmartBinFlow(
        screen=screen,
        pir=pir,
        scale=scale,
        on_lid_open=lambda: print("  [EVENT] MO NAP"),
        on_lid_close=lambda: print("  [EVENT] DONG NAP"),
    )
    print("[LIVE PIR FLOW] PIR=GPIO{} | MPR121={} | Nhan Ctrl+C de dung...".format(
        pir.pin_num, "ON" if sensor else "OFF"
    ))
    prev_st = None
    try:
        while True:
            label = "trong"
            if sensor is not None:
                label = sensor.classify(samples=4, track_empty=True)["label"]
            bat_pct, bat_v = screen.battery_monitor.read() if screen.battery_monitor else (None, None)
            if bat_pct is None:
                bat_pct = fake_bat
            st = flow.step(
                waste_label=label,
                wifi_ok=check_wifi_connected(),
                battery_pct=bat_pct,
                battery_v=bat_v,
            )
            if st != prev_st:
                print("  [STATE] ->", st)
                prev_st = st
            _sleep_ms(120)
    except KeyboardInterrupt:
        print("[LIVE PIR FLOW] Da dung.")


def run_sim_pir_sequence(screen, scale, wifi_sim, bat_sim):
    """Mo phong tron luong PIR + bo rac + dem nguoc 8s + dong nap khong can cam PIR."""
    print("[SIM PIR] 1. Phat hien nguoi -> Nap dang mo (2.5s)")
    screen.update_status(wifi_ok=wifi_sim, battery_pct=bat_sim)
    screen.show_lid_open()
    _sleep_ms(2500)

    print("[SIM PIR] 2. Bo rac huu co vao mam -> doc HX711 (3s)")
    w = scale.read_grams(samples=3) if scale else None
    screen.show_waste("huu_co", 145.6 if w is None else w)
    _sleep_ms(3000)

    print("[SIM PIR] 3. Het nguoi (PIR timeout) -> Dem nguoc 8 giay...")
    for s in range(8, 0, -1):
        screen.show_closing_countdown(s)
        _sleep_ms(1000)

    print("[SIM PIR] 4. Nap dang dong (2s) -> ve Phase 2 (Logo IUH + FET)")
    screen.show_lid_closing()
    _sleep_ms(2000)
    screen.show_idle()


def main():
    disp_pins = default_display_pins()
    hx_dout, hx_sck = default_hx711_pins()
    pir_pin = default_pir_pin()
    print("=== SMARTBIN TFT 2.8\" + PIR TEST ({}) ===".format(sys.platform))
    print("TFT pins :", disp_pins)
    print("HX711    : DOUT={}, SCK={}".format(hx_dout, hx_sck))
    print("PIR      : IN={}".format(pir_pin))

    bat = BatteryMonitor()
    screen = SmartBinScreen(rotation=1, battery_monitor=bat)
    scale = HX711Scale()
    pir = PIRSensor(pir_pin)

    if scale.tare(samples=6):
        print("HX711    : OK (calibrated={}, scale={})".format(scale.calibrated, scale.scale))
    else:
        print("HX711    : Chua phan hoi")

    wifi_sim = check_wifi_connected()
    bat_sim = 85
    rot = 1

    print("[BOOT] Phase 1 (5s) -> Phase 2 (Logo IUH + FET)...")
    screen.play_boot_intro(phase1_ms=5000, wifi_ok=wifi_sim, battery_pct=bat_sim)

    print("\n--- MENU TEST TUONG TAC ---")
    print("  i          : Chay lai boot intro 2 phase (Phase 1 5s -> Phase 2)")
    print("  d          : Demo nhanh tat ca man hinh")
    print("  s          : Mo phong tron luong PIR -> Mo nap -> Rac -> Dem nguoc 8s -> Dong nap")
    print("  p          : Chay live voi cam bien PIR that + Idle 10s/15s (Ctrl+C dung)")
    print("  f          : Chay live FULL (PIR + MPR121 + HX711 + Idle 10s/15s)")
    print("  0 / 1 / 2 / 3 : Phase 2 (Logo) / Vo co / Huu co / Kim loai")
    print("  t / c <g>  : Tare / Hieu chuan HX711 voi vat mau (vd: c 500)")
    print("  w / b <%>  : Doi icon Wi-Fi / gia lap % pin (vd: b 20)")
    print("  r / q      : Xoay 180 do / Thoat")

    while True:
        try:
            cmd = input("\nLenh > ").strip()
        except (EOFError, KeyboardInterrupt):
            break

        if cmd == "q":
            break
        elif cmd == "i":
            screen.play_boot_intro(phase1_ms=5000, wifi_ok=wifi_sim, battery_pct=bat_sim)
        elif cmd == "d":
            run_demo_cycle(screen)
        elif cmd == "s":
            run_sim_pir_sequence(screen, scale, wifi_sim, bat_sim)
        elif cmd == "p":
            run_live_pir_flow(screen, scale, pir, use_mpr121=False, fake_bat=bat_sim)
        elif cmd == "f":
            run_live_pir_flow(screen, scale, pir, use_mpr121=True, fake_bat=bat_sim)
        elif cmd == "0":
            screen.update("trong", wifi_ok=wifi_sim, battery_pct=bat_sim)
        elif cmd in ("1", "2", "3"):
            lbl = {"1": "vo_co", "2": "huu_co", "3": "kim_loai"}[cmd]
            w = screen.read_and_show(lbl, scale=scale, wifi_ok=wifi_sim, battery_pct=bat_sim)
            print("Hien thi {} | HX711={} g".format(lbl, w))
        elif cmd == "t":
            print("Tare:", "OK" if scale.tare(15) else "TIMEOUT")
        elif cmd.startswith("c "):
            try:
                g = float(cmd[2:].strip())
                print("CALIB SCALE =", scale.calibrate(g))
            except Exception as e:
                print("Loi calib:", e)
        elif cmd == "w":
            wifi_sim = not wifi_sim
            screen.draw_wifi_icon(wifi_sim)
            print("Wi-Fi =", "ON" if wifi_sim else "OFF")
        elif cmd.startswith("b "):
            try:
                bat_sim = max(0, min(100, int(cmd[2:].strip())))
                screen.draw_battery(bat_sim)
                print("Pin =", bat_sim, "%")
            except Exception as e:
                print("Loi pin:", e)
        elif cmd == "r":
            rot = 3 if rot == 1 else 1
            screen.set_rotation(rot)
            screen.update("trong", wifi_ok=wifi_sim, battery_pct=bat_sim)
        else:
            print("Khong hieu lenh:", cmd)


if __name__ == "__main__":
    main()
