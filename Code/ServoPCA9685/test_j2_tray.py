"""Test cham rieng servo J2 (CH14 - Khay MPR121) voi dung xung trong SystemFlow/config.py.
KHONG dieu khien J3 (CH15) - dam bao chot J3 da mo/khong vuong khay truoc khi chay!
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
        j3_enabled=False,
        step_us=6,
        step_delay_ms=35,
    )

    last_log = [None]

    def log_j2():
        us = sv._cur[sv.tray_ch]
        if last_log[0] is None or abs(us - last_log[0]) >= 100 or us in (sv.tray_home_us, sv.tray_dump_us):
            last_log[0] = us
            print("  J2 CH{}: {} us (~{:.1f} deg)".format(sv.tray_ch, us, _us_to_deg(us)))

    print("=== TEST CHAM RIENG J2 (CH{} - KHAY) ===".format(sv.tray_ch))
    print("NGANG = {} us ({:.1f} deg) | DO = {} us ({:.1f} deg)".format(
        sv.tray_home_us, _us_to_deg(sv.tray_home_us), sv.tray_dump_us, _us_to_deg(sv.tray_dump_us)
    ))
    print("Toc do cham: 6 us / 35 ms. KHONG kich J3. Nhan Ctrl+C de dung & tat PWM.")

    try:
        print("[1/3] Dua J2 ve vi tri NGANG ({} us)...".format(sv.tray_home_us))
        sv.set_us(sv.tray_ch, sv.tray_home_us)
        log_j2()
        time.sleep_ms(1500)

        print("[2/3] Quay cham J2 sang DO ({} -> {} us)...".format(sv.tray_home_us, sv.tray_dump_us))
        last_log[0] = None
        sv.tray_dump(on_step=log_j2)
        time.sleep_ms(2000)

        print("[3/3] Quay cham J2 ve lai NGANG ({} -> {} us)...".format(sv.tray_dump_us, sv.tray_home_us))
        last_log[0] = None
        sv.tray_home(on_step=log_j2)
        time.sleep_ms(1000)
        print("HOAN TAT TEST J2.")
    finally:
        sv.sleep()
        print("Da tat PWM PCA9685.")


if __name__ == "__main__":
    main()
