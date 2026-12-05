"""Cong cu test phan cung & calib MPR121 (MicroPython: ESP32 / Pico 2 W).

- Moi dot thu duoc ghi thang vao file `calib_samples.csv` (khong ton RAM, khong mat mau khi reset).
- Co lenh `u` de xoa nhanh dot 10 mau vua bam nham.
- Bam `f` de fit streaming O(1) RAM va luu `mpr121_model.json`.
"""

import gc
import json
import os
import sys
import time

from mpr121 import CLASS_NAMES, GRID_3X4, MPR121Classifier, WASTE_CLASSES, fit_model_from_file

BURST_COUNT = 10
BURST_DELAY_MS = 120
SAMPLES_FILE = "calib_samples.csv"


def _sleep_ms(ms):
    if hasattr(time, "sleep_ms"):
        time.sleep_ms(ms)
    else:
        time.sleep(ms / 1000.0)


def _file_exists(path):
    try:
        os.stat(path)
        return True
    except OSError:
        return False


def _scan_samples_file():
    """Tra ve (counts_dict, last_burst_id, last_label) tu calib_samples.csv."""
    counts = {"trong": 0, "vo_co": 0, "huu_co": 0, "kim_loai": 0}
    last_bid = 0
    last_lbl = None
    if not _file_exists(SAMPLES_FILE):
        return counts, last_bid, last_lbl
    with open(SAMPLES_FILE, "r") as f:
        for line in f:
            parts = line.strip().split(",", 2)
            if len(parts) < 2:
                continue
            bid = int(parts[0])
            lbl = parts[1]
            if lbl in counts:
                counts[lbl] += 1
            if bid >= last_bid:
                last_bid = bid
                last_lbl = lbl
    return counts, last_bid, last_lbl


def _undo_last_burst():
    counts, last_bid, last_lbl = _scan_samples_file()
    if last_bid == 0:
        print("Khong co dot mau nao de xoa.")
        return
    tmp = SAMPLES_FILE + ".tmp"
    removed = 0
    prefix = str(last_bid) + ","
    with open(SAMPLES_FILE, "r") as src, open(tmp, "w") as dst:
        for line in src:
            if line.startswith(prefix):
                removed += 1
            else:
                dst.write(line)
    os.remove(SAMPLES_FILE)
    os.rename(tmp, SAMPLES_FILE)
    gc.collect()
    print("Da xoa dot #{} ({} mau cua [{}]).".format(last_bid, removed, last_lbl))
    print_counts()


def print_status(sensor):
    print("\n=== THONG TIN PHAN CUNG MPR121 ===")
    print("Platform  :", sys.platform)
    print("I2C pins  : SDA={}, SCL={}, IRQ={}, addr={}".format(
        sensor.sda_pin, sensor.scl_pin, sensor.irq_pin, hex(sensor.addr)
    ))
    print("OOR_MASK  :", hex(sensor.oor_mask), "(0x0 = binh thuong)" if sensor.oor_mask == 0 else "(! Kiem tra day J1 / khay)")
    print("Model     :", "mpr121_model.json" if sensor.model_loaded else "FALLBACK (chua calib)")
    print("C0 (pF)   :", [round(x, 2) for x in sensor.c0_pf])
    print("CDC (uA)  :", [int(x) for x in sensor.cdc_ua])
    print("CDT (us)  :", sensor.cdt_us)


def print_grid(sensor):
    feat = sensor.read_features(samples=4)
    dpf = feat["dpf"]
    raw = feat["filtered"]
    print("\n--- MA TRAN 3x4 (Delta C pF | raw ADC) ---")
    for row in GRID_3X4:
        parts = []
        for ele in row:
            parts.append("E{:02d}(EL{:02d}):{:5.2f}pF/{:3.0f}".format(
                ele + 1, ele, dpf[ele], raw[ele]
            ))
        print(" | ".join(parts))
    print("max_dpf={:.3f} | sum_dpf={:.3f} | active_pads={}".format(
        feat["max_dpf"], feat["sum_dpf"], feat["active_pads"]
    ))


def live_test(sensor):
    print("\n--- LIVE TEST PHAN LOAI (Ctrl+C de dung | bam 't' truoc neu khay lech nen) ---")
    try:
        while True:
            res = sensor.classify(samples=5, track_empty=True)
            print("[{:21s}] conf={:.2f} | max={:6.3f}pF(E{:02d}) | sum={:6.3f}pF | pads={:2d} | cm={:.2f}".format(
                res["label_name"],
                res["confidence"],
                res["max_dpf"],
                res["peak_pad"],
                res["sum_dpf"],
                res["active_pads"],
                res["cm_pf"],
            ))
            _sleep_ms(300)
    except KeyboardInterrupt:
        print("--- Dung live test ---")


def capture_burst(sensor, label_key):
    counts, last_bid, _ = _scan_samples_file()
    bid = last_bid + 1
    print("Dot #{} - Dang thu {} mau cho [{}] (giu yen vat tren khay)...".format(
        bid, BURST_COUNT, CLASS_NAMES[label_key]
    ))
    max_sum = 0.0
    with open(SAMPLES_FILE, "a") as f:
        for idx in range(BURST_COUNT):
            feat = sensor.read_features(samples=5, track_empty=False)
            dpf = feat["dpf"]
            max_sum += feat["max_dpf"]
            line = "{},{},{}\n".format(bid, label_key, ",".join("{:.3f}".format(v) for v in dpf))
            f.write(line)
            print("  #{:02d}: max={:.3f}pF sum={:.3f}pF pads={}".format(
                idx + 1, feat["max_dpf"], feat["sum_dpf"], feat["active_pads"]
            ))
            _sleep_ms(BURST_DELAY_MS)
    gc.collect()
    total = counts[label_key] + BURST_COUNT
    print("=> Xong dot #{}! Tong mau [{}] = {} | max_dpf TB dot nay = {:.3f} pF (go 'u' neu bam nham)".format(
        bid, label_key, total, max_sum / BURST_COUNT
    ))


def print_counts():
    counts, last_bid, last_lbl = _scan_samples_file()
    print("So mau trong {}: trong={} | vo_co={} | huu_co={} | kim_loai={} (dot cuoi: #{} {})".format(
        SAMPLES_FILE, counts["trong"], counts["vo_co"], counts["huu_co"], counts["kim_loai"],
        last_bid, last_lbl or "-"
    ))


def print_menu():
    print("\n=== MENU TEST & CALIB MPR121 ===")
    print(" t : Tare khay trong (30 mau)")
    print(" g : Xem luoi dong 3x4 (E1..E12) de test tung o")
    print(" l : Live test phan loai lien tuc (Ctrl+C de dung)")
    print(" 0 : Thu 10 mau KHAY TRONG (do nhieu nen)")
    print(" 1 : Thu 10 mau RAC VO CO (nhua, giay, nilong...)")
    print(" 2 : Thu 10 mau RAC HUU CO (rau, vo trai cay, do am...)")
    print(" 3 : Thu 10 mau RAC KIM LOAI TAI CHE (lon nhom, sat...)")
    print(" u : Undo - xoa dot 10 mau vua thu gan nhat")
    print(" f : Fit & luu mpr121_model.json (streaming, khong tran RAM)")
    print(" p : Xem noi dung model dang dung")
    print(" d : Xoa toan bo file mau calib_samples.csv de lam lai")
    print(" r : Re-init MPR121 (Auto-Config lai khi khay trong)")
    print(" q : Thoat")


def main():
    gc.collect()
    print("Khoi dong MPR121 (dam bao KHAY TRONG)...")
    try:
        sensor = MPR121Classifier()
    except Exception as err:
        print("LOI KHOI TAO:", err)
        print("Kiem tra day: 3.3V (KHONG dung 5V), GND, ADDR->GND, SDA, SCL.")
        return

    print_status(sensor)
    print_counts()
    print_menu()

    while True:
        try:
            cmd = input("\nLenh (h=menu): ").strip().lower()
        except (EOFError, KeyboardInterrupt):
            print("\nThoat.")
            break

        if not cmd:
            continue
        if cmd in ("h", "?"):
            print_menu()
            print_counts()
        elif cmd == "t":
            c0 = sensor.tare(30)
            print("Tare OK. C0 (pF):", [round(x, 2) for x in c0])
        elif cmd == "g":
            print_grid(sensor)
        elif cmd == "l":
            live_test(sensor)
        elif cmd == "0":
            capture_burst(sensor, "trong")
        elif cmd == "1":
            capture_burst(sensor, "vo_co")
        elif cmd == "2":
            capture_burst(sensor, "huu_co")
        elif cmd == "3":
            capture_burst(sensor, "kim_loai")
        elif cmd == "u":
            _undo_last_burst()
        elif cmd == "f":
            try:
                if not _file_exists(SAMPLES_FILE):
                    raise ValueError("Chua co file " + SAMPLES_FILE)
                model, summary = fit_model_from_file(SAMPLES_FILE)
                path = sensor.save_model(model)
                print("\n=== CALIB THANH CONG -> DA LUU:", path, "===")
                for lbl in WASTE_CLASSES:
                    n, mn, avg, mx = summary[lbl]
                    print("  {:8s}: n={:3d} | max_dpf min={:.2f} avg={:.2f} max={:.2f} pF".format(
                        lbl, n, mn, avg, mx
                    ))
                print("\n--- COPY JSON NAY VAO mpr121_model.json TREN PICO 2 W ---")
                print(json.dumps(model))
                print("---------------------------------------------------------")
            except Exception as err:
                print("KHONG THE FIT:", err)
                print_counts()
        elif cmd == "p":
            print(json.dumps(sensor.model))
        elif cmd == "d":
            if _file_exists(SAMPLES_FILE):
                os.remove(SAMPLES_FILE)
            gc.collect()
            print("Da xoa toan bo mau calib.")
        elif cmd == "r":
            sensor.init()
            print_status(sensor)
        elif cmd == "q":
            print("Thoat.")
            break
        else:
            print("Lenh khong hop le. Go 'h' de xem menu.")


if __name__ == "__main__":
    main()
