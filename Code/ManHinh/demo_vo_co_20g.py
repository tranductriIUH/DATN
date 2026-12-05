"""Hien thi tinh man hinh TFT trang thai phan loai rac vo co, khoi luong 20g."""

import sys

for _p in ("ManHinh", "Battery", "SystemFlow", ".", "../Battery", "../SystemFlow"):
    if _p not in sys.path:
        sys.path.append(_p)

import config as cfg
from battery_monitor import BatteryMonitor4S
from screen_ui import SmartBinScreen

battery = BatteryMonitor4S(cfg.BATTERY_ADC_PIN, (cfg.BATTERY_4S_R26 + cfg.BATTERY_4S_R27) / cfg.BATTERY_4S_R27)
screen = SmartBinScreen(rotation=1, battery_monitor=battery)
screen.update_status(mqtt_state="disconnected")
screen.show_waste("vo_co", 20.0)
