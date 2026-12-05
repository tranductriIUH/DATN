"""Self-check cuc bo cho mpr121.py tren PC Python (khong can phan cung)."""

import os
import tempfile

import mpr121


class FakeI2C:
    def __init__(self, addr=0x5A):
        self.addr = addr
        self.regs = {}
        self.filtered = [720] * 12

    def scan(self):
        return [self.addr]

    def writeto_mem(self, addr, reg, data):
        assert addr == self.addr
        self.regs[reg] = data[0]

    def readfrom_mem(self, addr, reg, length):
        assert addr == self.addr
        if reg == 0x00:
            return bytes([0x00, 0x00])
        if reg == 0x02:
            return bytes([0x00, 0x00])
        if reg == 0x5C:
            return bytes([0x50, 0x2A])
        if reg == 0x5F:
            return bytes([16] * 12)
        if reg == 0x6C:
            return bytes([0x11] * 6)
        if reg == 0x04:
            out = bytearray()
            for v in self.filtered:
                out.append(v & 0xFF)
                out.append((v >> 8) & 0x03)
            return bytes(out)
        return bytes(length)


def _adc_for_dpf(c0, dpf):
    # Nguoc cong thuc C = (16 * 0.5 * 1024) / (adc * 3.3)
    return int(round((16.0 * 0.5 * 1024.0) / ((c0 + dpf) * 3.3)))


def run_checks():
    i2c = FakeI2C()
    model_path = os.path.join(tempfile.gettempdir(), "test_mpr121_model.json")
    if os.path.exists(model_path):
        os.remove(model_path)

    sensor = mpr121.MPR121Classifier(i2c=i2c, model_path=model_path)
    assert sensor.ready and sensor.oor_mask == 0
    assert i2c.regs[0x7B] == 0xE9
    assert i2c.regs[0x5E] == 0x4C  # Baseline tracking phan cung bi khoa sau init

    c0 = sensor.c0_pf[0]
    empty_rows = [[0.02] * 12 for _ in range(5)]
    samples = {
        "vo_co": [[0.45, 0.30, 0.05] + [0.01] * 9 for _ in range(6)],
        "huu_co": [[2.40, 1.90, 1.40, 0.80] + [0.02] * 8 for _ in range(6)],
        "kim_loai": [[8.50, 6.20, 4.10] + [0.02] * 9 for _ in range(6)],
    }
    model = mpr121.fit_model(samples, empty_rows)
    sensor.save_model(model)

    reloaded = mpr121.MPR121Classifier(i2c=i2c, model_path=model_path)
    assert reloaded.model_loaded

    cases = (
        ("trong", [0.0] * 12),
        ("vo_co", [0.48, 0.28] + [0.0] * 10),
        ("huu_co", [2.30, 1.85, 1.30, 0.70] + [0.0] * 8),
        ("kim_loai", [9.00, 6.00, 4.20] + [0.0] * 9),
    )
    for expected, dpf_vec in cases:
        i2c.filtered = [_adc_for_dpf(c0, d) for d in dpf_vec]
        res = reloaded.classify(samples=5, track_empty=False)
        assert res["label"] == expected, f"Expected {expected}, got {res}"

    # Kiem tra khu nhieu dong pha (ca 12 o cung tang +0.40pF van phai bao trong)
    i2c.filtered = [_adc_for_dpf(c0, 0.40) for _ in range(12)]
    cm_res = reloaded.classify(samples=5, track_empty=True)
    assert cm_res["label"] == "trong", f"Common-mode drift failed: {cm_res}"

    # Kiem tra streaming fit_model_from_file voi 300 mau
    csv_path = os.path.join(tempfile.gettempdir(), "test_calib_samples.csv")
    with open(csv_path, "w") as f:
        bid = 1
        for row in empty_rows * 4:
            f.write("{},trong,{}\n".format(bid, ",".join(str(x) for x in row)))
        for lbl, rows in samples.items():
            bid += 1
            for row in rows * 16:
                f.write("{},{},{}\n".format(bid, lbl, ",".join(str(x) for x in row)))
    s_model, summary = mpr121.fit_model_from_file(csv_path)
    assert summary["vo_co"][0] == 96 and summary["huu_co"][0] == 96 and summary["kim_loai"][0] == 96
    assert s_model["classes"]["vo_co"]["mu"] == model["classes"]["vo_co"]["mu"]
    assert s_model["classes"]["kim_loai"]["mu"] == model["classes"]["kim_loai"]["mu"]

    os.remove(csv_path)
    os.remove(model_path)
    print("ALL_CHECKS_PASSED")


if __name__ == "__main__":
    run_checks()
