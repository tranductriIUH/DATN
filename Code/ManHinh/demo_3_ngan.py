"""Hien thi tinh man hinh TFT trang thai 3 ngan rac (% muc day + tong khoi luong)."""

import sys

for _p in ("ManHinh", "Battery", "SystemFlow", ".", "../Battery", "../SystemFlow"):
    if _p not in sys.path:
        sys.path.append(_p)

import config as cfg
from battery_monitor import BatteryMonitor4S
from screen_ui import SmartBinScreen

SAMPLE_STATS = {
    "huu_co": {"fill_pct": 21.0, "weight_g": 126.0},
    "vo_co": {"fill_pct": 37.0, "weight_g": 674.0},
    "kim_loai": {"fill_pct": 0.0, "weight_g": 0.0},
}

battery = BatteryMonitor4S(cfg.BATTERY_ADC_PIN, (cfg.BATTERY_4S_R26 + cfg.BATTERY_4S_R27) / cfg.BATTERY_4S_R27)
screen = SmartBinScreen(rotation=1, battery_monitor=battery)
screen.update_status(mqtt_state="disconnected")
screen.show_lockdown_summary(SAMPLE_STATS)
