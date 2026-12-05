# SmartBin IoT - Module Màn Hình TFT 2.8" (`D:\DATN\Final\Code\ManHinh`)

Module hiển thị MicroPython viết di động cho cả **ESP32 (test tạm)** và **Raspberry Pi Pico 2 W (MainBoard PCB `SmartBinIoT_SCH.pdf`)**. Tự chọn chân theo `sys.platform == "esp32"`.

## 1. Đã hoàn thành & trạng thái kiểm chứng
- **Đã test thực tế trên ESP32 + màn hình `2.8 TFT SPI 240X320 V1.2` (ILI9341):**
  - Driver SPI [ili9341.py](ili9341.py) (`20 MHz` trên ESP32 GPIO matrix, `24 MHz` trên Pico 2 W; `bl_active_low=True` cho P-MOSFET `AO3401A` trên MainBoard PCB).
  - Logo chính thức IUH 2025 (`80x92`) + Khoa FET IUH (`81x92`) nén RLE 16 màu trong [logos_data.py](logos_data.py).
  - Giao diện [screen_ui.py](screen_ui.py): thanh trạng thái luôn hiển thị Wi-Fi (góc trên trái: gạch chéo đỏ / sóng xanh) + Pin (góc trên phải: `%` + icon màu), Phase 1 gọn (`THÙNG RÁC THÔNG MINH` + `GVHD: TS. HUỲNH MINH NGỌC` + tên 2 thành viên), Phase 2 (Logo IUH + FET IUH), màn hình loại rác không khung + khối lượng HX711 cập nhật cục bộ không nhấp nháy, các màn hình nắp mở / đếm ngược 8s / nắp đang đóng.
- **Đã kiểm chứng logic qua unit test PC ([test_screen_logic.py](test_screen_logic.py)), CHƯA nối phần cứng thật lên ESP32:**
  - [hx711_scale.py](hx711_scale.py): đọc HX711 bọc `disable_irq`, lọc trimmed mean, lưu/tải `hx711_calib.json`.
  - [bin_flow.py](bin_flow.py): máy trạng thái non-blocking `SmartBinFlow` (Boot Phase 1 `5s` -> Phase 2 -> Idle `10s` hiện lại Phase 1 `5s` rồi lặp mỗi `15s`; PIR mở nắp -> phân loại + cân -> hết PIR timeout -> đếm ngược `8s` -> đóng nắp `2s` -> Phase 2).
  - `BatteryMonitor` trong [screen_ui.py](screen_ui.py): đọc ADC 3S Li-ion `9.0V–12.6V` qua cầu phân áp `100k/27k`.

## 2. Danh sách PLACEHOLDER cần hoàn thiện khi chuyển sang Pico 2 W
1. **Điều khiển cơ cấu đóng/mở nắp (`bin_flow.py` -> `SmartBinFlow`):**
   - `on_lid_open` và `on_lid_close` hiện là callback `None` (chỉ in log trong [test_esp32_screen.py](test_esp32_screen.py)). Khi tích hợp vào `main.py` trên Pico 2 W, gắn hàm điều khiển động cơ DC cầu H `BTS7960` (`GP14`/`GP15`) hoặc servo nắp vào 2 callback này; chỉnh `closing_duration_ms` khớp thời gian đóng thực tế.
2. **Cảm biến PIR HC-SR501 (`bin_flow.py` -> `PIRSensor`):**
   - Chưa test phần cứng PIR thật cùng màn hình. Chân mặc định trên Pico 2 W đã khớp `SmartBinIoT_SCH.pdf` (`PIR_IN = GP11`). Cần tinh chỉnh `confirm_ms` (hiện `200ms`) và `pir_timeout_ms` (hiện `2000ms`) theo độ trễ biến trở trên module HC-SR501 thực tế.
3. **Cân tải trọng HX711 (`hx711_scale.py` -> `HX711Scale`):**
   - `scale` mặc định là `1.0` (chưa hiệu chuẩn với Load Cell trên mâm phân loại). Khi lắp lên Pico 2 W (`DOUT=GP26`, `SCK=GP27`), cần chạy `scale.tare()` và `scale.calibrate(known_grams)` để sinh file `hx711_calib.json`.
4. **Phân loại rác MPR121 (`D:\DATN\Final\Code\MPR121\mpr121.py`):**
   - Trong [bin_flow.py](bin_flow.py), `waste_label` (`"trong"`, `"vo_co"`, `"huu_co"`, `"kim_loai"`) được truyền từ ngoài vào `flow.step(waste_label=...)`. Khi ghép trên Pico 2 W, import `MPR121Classifier` (`SDA=GP8`, `SCL=GP9`, `IRQ=GP10`) và truyền `res["label"]`.
5. **Đo pin 3S (`screen_ui.py` -> `BatteryMonitor`):**
   - Hiện `test_esp32_screen.py` dùng giá trị giả lập `85%` khi không cắm mạch chia áp. Trên Pico 2 W, `BatteryMonitor()` tự đọc `GP28` (`R26=100k` / `R27=27k`); nếu dùng thêm IC sạc `INA219` (`I2C0 0x41`), chỉ cần truyền `battery_pct=...` trực tiếp vào `flow.step(...)`.
6. **Cảm biến siêu âm HC-SR04 / báo đầy thùng / MQTT:**
   - Không nằm trong phạm vi module màn hình; `main.py` trên Pico 2 W giữ nguyên logic MQTT và gọi `flow.step(...)` trong vòng lặp chính.

## 3. Bảng chân mặc định (tự chuyển theo `sys.platform`)
| Khối | ESP32 (test tạm) | Pico 2 W (`SmartBinIoT_SCH.pdf`) |
|---|---|---|
| TFT SPI | `SPI(1)` SCK=`G14`, MOSI=`G13`, MISO=`G32`, CS=`G25`, RST=`G26`, DC=`G27`, BL=`G33` (active-high) | `SPI(0)` SCK=`GP18`, MOSI=`GP19`, MISO=`GP16`, CS=`GP17`, RST=`GP21`, DC=`GP22`, BL=`GP20` (active-low) |
| HX711 | DOUT=`G16`, SCK=`G17` | DOUT=`GP26`, SCK=`GP27` |
| PIR HC-SR501 | IN=`G21` | IN=`GP11` |
| Pin ADC 3S | `G34` (ADC1) | `GP28` (ADC2, `100k/27k`) |
| MPR121 (tách riêng) | SDA=`G19`, SCL=`G18`, IRQ=`G4` | SDA=`GP8`, SCL=`GP9`, IRQ=`GP10` |

## 4. Mẫu tích hợp nhanh vào `main.py` trên Pico 2 W
```python
import time
from screen_ui import SmartBinScreen, BatteryMonitor
from hx711_scale import HX711Scale
from bin_flow import PIRSensor, SmartBinFlow
from mpr121 import MPR121Classifier

screen = SmartBinScreen(battery_monitor=BatteryMonitor())
scale = HX711Scale()
scale.tare()
pir = PIRSensor()
mpr = MPR121Classifier()

flow = SmartBinFlow(
    screen=screen,
    pir=pir,
    scale=scale,
    on_lid_open=open_lid_motor,    # PLACEHOLDER(Pico2W): gan ham mo nap that
    on_lid_close=close_lid_motor,  # PLACEHOLDER(Pico2W): gan ham dong nap that
)

while True:
    res = mpr.classify(samples=4, track_empty=True)
    flow.step(waste_label=res["label"])
    time.sleep_ms(100)
```
