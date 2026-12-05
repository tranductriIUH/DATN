import os
import sys
import time

for thumuc in (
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
    if thumuc not in sys.path:
        sys.path.append(thumuc)

from machine import I2C, Pin

import config as cfg
from battery_monitor import cam_bien_pin
from boot_selftest import khoidong
from dc_motor import dc
from hx711_sensor import hx711
from lockdown_flow import lockdown
from main_flow import luongchinh
from mpr121 import mpr121
from mqtt_placeholder import mqtt
from pir_sensor import pir
from pn532_rfid import pn532, rfid
from screen_ui import manhinh
from servo_controller import servo
from ultrasonic_sensor import sieuam
from waste_cache import bonho


def timtep(tentep, thumuc):
    if thumuc in os.listdir() and tentep in os.listdir(thumuc):
        return thumuc + "/" + tentep
    return tentep


# main
def main():
    i2c0 = I2C(0, sda=Pin(cfg.i2c0_sda), scl=Pin(cfg.i2c0_scl), freq=cfg.i2c0_freq)
    i2c1 = I2C(1, sda=Pin(cfg.i2c1_sda), scl=Pin(cfg.i2c1_scl), freq=cfg.i2c1_freq)

    cbpin = cam_bien_pin(cfg.pin_adc, (cfg.pin_r26 + cfg.pin_r27) / cfg.pin_r27)
    mh = manhinh(xoay=1, pin=cbpin)
    can = hx711(cfg.hx_dout, cfg.hx_sck, calib=timtep(cfg.hx_calib, "HX711"))
    cbpir = pir(cfg.pir_chan, cfg.pir_tgian)
    cbsa = sieuam(cfg.us_trig, cfg.us_echo, cfg.kcrong_cm, cfg.thung_cm)
    cbmpr = mpr121(i2c=i2c0, irq=cfg.mpr_irq, addr=cfg.mpr_addr, tepmodel=timtep("mpr121_model.json", "MPR121"))
    cbrfid = rfid(
        daudoc=pn532(id=cfg.rfid_uart, tx=cfg.rfid_tx, rx=cfg.rfid_rx, baud=cfg.rfid_baud),
        tepthe=timtep("rfid_cards.json", "RFID PN532"),
        tuinit=False,
    )
    sv = servo(
        i2c=i2c1,
        addr=cfg.pca_addr,
        knap=cfg.j1_kenh,
        dongnap=cfg.j1_dong,
        monap=cfg.j1_mo,
        kkhay=cfg.j2_kenh,
        khayngang=cfg.j2_ngang,
        khaydo=cfg.j2_do,
        batj3=cfg.batj3,
        kj3=cfg.j3_kenh,
        khoaj3=cfg.j3_khoa,
        moj3=cfg.j3_mo,
        buoc=cfg.sv_buoc,
        tre_ms=cfg.sv_tre,
    )
    motor = dc(cfg.dc_rpwm, cfg.dc_lpwm, cfg.dc_freq, cfg.dc_tocdo, cfg.dc_thuanrpwm)
    cbmqtt = mqtt()
    cbbnho = bonho()

    kd = khoidong(mh, sv, motor, can, cbpir, cbsa, cbmpr, cbrfid, cbmqtt)
    bold = lockdown(mh, sv, motor, cbrfid, cbsa, cbpir, cbbnho, cbmqtt)

    try:
        kd.chay()
        ht = luongchinh(mh, sv, motor, can, cbpir, cbmpr, cbrfid, cbbnho, cbmqtt, bold)
        while True:
            ht.chaybuoc()
            time.sleep_ms(cfg.treloop_ms)
    finally:
        motor.dung()
        sv.ngu()


if __name__ == "__main__":
    main()
