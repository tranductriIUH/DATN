import json
import os
import time
import machine
from machine import Pin

gioihan = 8_000_000


def co_tep(duong_dan):
    if "/" in duong_dan:
        thu_muc, ten_tep = duong_dan.rsplit("/", 1)
        if thu_muc not in os.listdir():
            return False
        return ten_tep in os.listdir(thu_muc)
    return duong_dan in os.listdir()


def ma_24bit(raw):
    raw &= 0xFFFFFF
    return raw - 0x1000000 if (raw & 0x800000) else raw


def trung_binh(ds):
    n = len(ds)
    if not n:
        return None
    sapxep = sorted(ds)
    if n >= 5:
        cat = max(1, n // 5)
        sapxep = sapxep[cat : n - cat]
    return sum(sapxep) / float(len(sapxep))


# main
class hx711:
    def __init__(self, dout=26, sck=27, khuechdai=128, timeout=400, calib="hx711_calib.json"):
        self.dout = Pin(int(dout), Pin.IN)
        self.sck = Pin(int(sck), Pin.OUT)
        self.sck.value(0)
        self.xung_kd = {128: 1, 64: 3, 32: 2}.get(khuechdai, 1)
        self.timeout = int(timeout)
        self.calib = calib
        self.diem_khong = 0.0
        self.he_so = 1.0
        self.da_calib = False
        self.dang_ngu = False
        self.napcalib()

    def napcalib(self, duong_dan=None):
        ds = (duong_dan,) if duong_dan else (self.calib, "HX711/" + self.calib)
        for duong in ds:
            if co_tep(duong):
                with open(duong, "r") as tep:
                    du_lieu = json.load(tep)
                hs = float(du_lieu.get("scale", 0.0))
                if abs(hs) > 1e-6:
                    self.he_so = hs
                    self.da_calib = True
                    self.diem_khong = float(du_lieu.get("offset", self.diem_khong))
                    return True
        return False

    def ngu(self):
        self.sck.value(1)
        time.sleep_us(100)
        self.dang_ngu = True

    def thuc(self):
        if not self.dang_ngu:
            return
        self.sck.value(0)
        time.sleep_ms(120)
        self.dang_ngu = False
        self.doc_1lan()

    def dat_lai(self):
        self.sck.value(1)
        time.sleep_us(100)
        self.sck.value(0)
        time.sleep_ms(120)
        self.dang_ngu = False

    def doc_1lan(self):
        if self.dang_ngu:
            self.thuc()
        moc_ms = time.ticks_ms()
        while self.dout.value():
            if time.ticks_diff(time.ticks_ms(), moc_ms) > self.timeout:
                return None
            time.sleep_ms(1)

        tt_ngat = machine.disable_irq()
        try:
            raw = 0
            for _ in range(24):
                self.sck.value(1)
                time.sleep_us(1)
                raw = (raw << 1) | (self.dout.value() & 1)
                self.sck.value(0)
                time.sleep_us(1)
            for _ in range(self.xung_kd):
                self.sck.value(1)
                time.sleep_us(1)
                self.sck.value(0)
                time.sleep_us(1)
        finally:
            machine.enable_irq(tt_ngat)
        return ma_24bit(raw)

    def doc_raw(self, so_mau=5):
        ds = []
        for _ in range(so_mau):
            gt = self.doc_1lan()
            if gt is not None:
                ds.append(gt)
        return trung_binh(ds)

    def tru_bi(self, so_mau=10):
        self.dat_lai()
        self.doc_1lan()
        tb = self.doc_raw(so_mau)
        if tb is None:
            return False
        self.diem_khong = tb
        return True

    def doc_gam(self, so_mau=3):
        tb = self.doc_raw(so_mau)
        if tb is None:
            return None
        return round(max(0.0, (tb - self.diem_khong) / self.he_so), 1)

    def check(self):
        self.dat_lai()
        self.doc_1lan()
        raw = self.doc_raw(so_mau=3)
        if raw is None:
            return False, "timeout"
        if abs(raw) >= gioihan:
            return False, "bao hoa {}".format(int(raw))
        return True, "raw={}".format(int(raw))
