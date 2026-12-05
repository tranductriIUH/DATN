"""Test cham servo J1 (CH13 - Nap thung) voi dung xung trong SystemFlow/config.py.
Nhan Ctrl+C bat ky luc nao de dung va tat PWM an toan.
"""

import sys
import time

for _p in ("SystemFlow", "ServoPCA9685", "../SystemFlow", "."):
    if _p not in sys.path:
        sys.path.append(_p)

import config as cfg
from servo_controller import ServoController


def _us_to_deg(us):
    return (us - 500) * 180.0 / 2000.0


def main():
    sv = ServoController(
        sda_pin=cfg.I2C1_SDA_PIN,
        scl_pin=cfg.I2C1_SCL_PIN,
        addr=cfg.PCA9685_ADDR,
        freq=cfg.I2C1_FREQ,
        lid_ch=cfg.SERVO_LID_CH,
        lid_close_us=cfg.SERVO_LID_CLOSE_US,
        lid_open_us=cfg.SERVO_LID_OPEN_US,
        tray_ch=cfg.SERVO_TRAY_CH,
        tray_home_us=cfg.SERVO_TRAY_HOME_US,
        tray_dump_us=cfg.SERVO_TRAY_DUMP_US,
        j3_enabled=cfg.SERVO_J3_ENABLED,
        j3_ch=cfg.SERVO_J3_CH,
        j3_lock_us=cfg.SERVO_J3_LOCK_US,
        j3_unlock_us=cfg.SERVO_J3_UNLOCK_US,
        step_us=6,
        step_delay_ms=35,
    )

    last_log = [None]

    def log_j1():
        us = sv._cur[sv.lid_ch]
        if last_log[0] is None or abs(us - last_log[0]) >= 100 or us in (sv.lid_close_us, sv.lid_open_us):
            last_log[0] = us
            print("  J1 CH{}: {} us (~{:.1f} deg)".format(sv.lid_ch, us, _us_to_deg(us)))

    print("=== TEST CHAM J1 (CH{} - NAP) ===".format(sv.lid_ch))
    print("DONG = {} us ({:.1f} deg) | MO = {} us ({:.1f} deg)".format(
        sv.lid_close_us, _us_to_deg(sv.lid_close_us), sv.lid_open_us, _us_to_deg(sv.lid_open_us)
    ))
    print("Toc do cham: 6 us / 35 ms. Nhan Ctrl+C de dung & tat PWM.")

    try:
        print("[1/3] Dua J1 ve vi tri DONG ({} us)...".format(sv.lid_close_us))
        sv.set_us(sv.lid_ch, sv.lid_close_us)
        log_j1()
        time.sleep_ms(1500)

        print("[2/3] Quay cham J1 sang MO ({} -> {} us)...".format(sv.lid_close_us, sv.lid_open_us))
        last_log[0] = None
        sv.open_lid(on_step=log_j1)
        time.sleep_ms(2000)

        print("[3/3] Quay cham J1 ve lai DONG ({} -> {} us)...".format(sv.lid_open_us, sv.lid_close_us))
        last_log[0] = None
        sv.close_lid(on_step=log_j1)
        time.sleep_ms(1000)
        print("HOAN TAT TEST J1.")
    finally:
        sv.sleep()
        print("Da tat PWM PCA9685.")


if __name__ == "__main__":
    main()
