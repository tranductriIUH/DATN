import json
import math
import os
import time
from machine import I2C, Pin

nhomrac = ("vo_co", "huu_co", "kim_loai")

tennhom = {
    "trong": "Khay trong",
    "vo_co": "Rac vo co",
    "huu_co": "Rac huu co",
    "kim_loai": "Rac kim loai tai che",
}

model_md = {
    "version": 3,
    "vdd": 3.3,
    "pad_active_pf": 0.30,
    "empty_gate_pf": 0.28,
    "empty_sum_pf": 0.55,
    "classes": {
        "vo_co": {"mu": [0.45, 0.80, 1.8, 0.40], "std": [0.30, 0.45, 1.3, 0.28]},
        "huu_co": {"mu": [1.80, 2.50, 3.0, 1.50], "std": [0.50, 0.60, 1.7, 0.45]},
        "kim_loai": {"mu": [3.70, 4.30, 2.5, 3.30], "std": [0.90, 0.95, 1.9, 0.85]},
    },
}


def cotep(duongdan):
    if "/" in duongdan:
        thumuc, tentep = duongdan.rsplit("/", 1)
        if thumuc not in os.listdir():
            return False
        return tentep in os.listdir(thumuc)
    return duongdan in os.listdir()


def giaicdt(ma):
    if ma == 0:
        return 0.5
    return 0.5 * float(1 << (ma - 1))


def trichdt(dpf, nguongo=0.25):
    lonnhat = 0.0
    tong = 0.0
    tongkich = 0.0
    sokich = 0
    for gt in dpf:
        if gt < 0.0:
            gt = 0.0
        if gt > lonnhat:
            lonnhat = gt
        tong += gt
        if gt >= nguongo:
            sokich += 1
            tongkich += gt
    tbkich = (tongkich / sokich) if sokich > 0 else 0.0
    return {
        "max_dpf": round(lonnhat, 3),
        "tong_dpf": round(tong, 3),
        "sokich": sokich,
        "tbkich": round(tbkich, 3),
    }


def taovec(dt):
    return (
        math.log(1.0 + dt["max_dpf"]),
        math.log(1.0 + dt["tong_dpf"]),
        float(dt["sokich"]),
        math.log(1.0 + dt["tbkich"]),
    )


# main
class mpr121:
    def __init__(self, i2c=None, sda=8, scl=9, irq=10, addr=0x5A, freq=100_000, tepmodel="mpr121_model.json", tuinit=True):
        self.sda = int(sda)
        self.scl = int(scl)
        self.chanirq = irq
        self.addr = addr
        self.tepmodel = tepmodel
        self.irq = Pin(self.chanirq, Pin.IN, Pin.PULL_UP) if self.chanirq is not None else None
        self.i2c = i2c if i2c is not None else I2C(0, scl=Pin(self.scl), sda=Pin(self.sda), freq=freq)
        self.model = model_md
        self.danapmodel = False
        self.napmodel(tepmodel)
        self.cdc = [16.0] * 12
        self.cdt = [0.5] * 12
        self.mocloc = [720.0] * 12
        self.c0 = [20.0] * 12
        self.maloi = 0
        self.sansang = False
        self.dangngu = False
        if tuinit:
            self.init()

    def napmodel(self, duongdan=None):
        duong = self.tepmodel if duongdan is None else duongdan
        if cotep(duong):
            with open(duong, "r") as tep:
                dl = json.load(tep)
            if isinstance(dl, dict) and dl.get("classes"):
                self.model = dl
                self.danapmodel = True
                return True
        return False

    def ghireg(self, reg, gt):
        self.i2c.writeto_mem(self.addr, reg, bytes([gt & 0xFF]))

    def docreg(self, reg, dai):
        return self.i2c.readfrom_mem(self.addr, reg, dai)

    def tinhpf(self, kenh, loc):
        gt = 16.0 if loc < 16.0 else float(loc)
        vdd = float(self.model.get("vdd", 3.3))
        return (self.cdc[kenh] * self.cdt[kenh] * 1024.0) / (gt * vdd)

    def init(self, mautrubi=30):
        if self.addr not in self.i2c.scan():
            self.sansang = False
            return False
        self.ghireg(0x80, 0x63)
        time.sleep_ms(15)
        self.ghireg(0x5E, 0x00)
        tt = self.docreg(0x00, 2)
        if tt[1] & 0x80:
            self.ghireg(0x01, 0x80)
        cauhinhnen = (0x01, 0x01, 0x0E, 0x00, 0x01, 0x05, 0x01, 0x00, 0x00, 0x00, 0x00)
        for i, gt in enumerate(cauhinhnen):
            self.ghireg(0x2B + i, gt)
        for k in range(12):
            self.ghireg(0x41 + 2 * k, 12)
            self.ghireg(0x42 + 2 * k, 6)
        self.ghireg(0x5B, 0x11)
        self.ghireg(0x5C, 0xD0)
        self.ghireg(0x5D, 0x3A)
        self.ghireg(0x7D, 200)
        self.ghireg(0x7E, 130)
        self.ghireg(0x7F, 180)
        self.ghireg(0x7C, 0x00)
        self.ghireg(0x7B, 0xE9)
        self.ghireg(0x5E, 0x8C)
        time.sleep_ms(220)
        self.ghireg(0x5E, 0x4C)
        time.sleep_ms(50)
        oor = self.docreg(0x02, 2)
        self.maloi = oor[0] | ((oor[1] & 0x0F) << 8)
        cfg = self.docreg(0x5C, 2)
        rawcdc = self.docreg(0x5F, 12)
        rawcdt = self.docreg(0x6C, 6)
        cdc_chung = cfg[0] & 0x3F
        cdt_chung = (cfg[1] >> 5) & 0x07
        for i in range(12):
            c = rawcdc[i] & 0x3F
            self.cdc[i] = float(c if c else cdc_chung)
            ma = (rawcdt[i // 2] >> (4 if (i % 2) else 0)) & 0x07
            self.cdt[i] = giaicdt(ma if ma else cdt_chung)
        self.trubi(mautrubi)
        self.sansang = True
        self.dangngu = False
        return True

    def ngu(self):
        if self.sansang and not self.dangngu:
            self.ghireg(0x5E, 0x00)
            self.dangngu = True

    def thuc(self):
        if self.sansang and self.dangngu:
            self.ghireg(0x5E, 0x4C)
            time.sleep_ms(160)
            self.dangngu = False

    def docloc(self):
        if self.dangngu:
            self.thuc()
        raw = self.docreg(0x04, 24)
        return [raw[2 * i] | ((raw[2 * i + 1] & 0x03) << 8) for i in range(12)]

    def trubi(self, somau=30):
        tong = [0.0] * 12
        for _ in range(somau):
            gt = self.docloc()
            for i in range(12):
                tong[i] += gt[i]
            time.sleep_ms(12)
        for i in range(12):
            self.mocloc[i] = tong[i] / somau
            self.c0[i] = self.tinhpf(i, self.mocloc[i])
        return self.c0

    def docdt(self, somau=5, bamtrong=False):
        khung = [[] for _ in range(12)]
        for lan in range(somau):
            gt = self.docloc()
            for i in range(12):
                khung[i].append(gt[i])
            if lan + 1 < somau:
                time.sleep_ms(12)
        tbloc = []
        cmoi = []
        chenh = []
        for i in range(12):
            sapxep = sorted(khung[i])
            if len(sapxep) >= 4:
                sapxep = sapxep[1:-1]
            tb = sum(sapxep) / float(len(sapxep))
            tbloc.append(tb)
            cn = self.tinhpf(i, tb)
            cmoi.append(cn)
            chenh.append(cn - self.c0[i])
        nhieuchung = sorted(chenh)[2]
        if nhieuchung < 0.0:
            nhieuchung = 0.0
        dpf = []
        ocao = 0
        gtcao = -1.0
        for i in range(12):
            hieu = chenh[i] - nhieuchung
            if hieu < 0.0:
                hieu = 0.0
            if hieu > gtcao:
                gtcao = hieu
                ocao = i
            dpf.append(round(hieu, 3))
        nguongo = float(self.model.get("pad_active_pf", 0.30))
        dt = trichdt(dpf, nguongo)
        dt["dpf"] = dpf
        dt["loc"] = [round(gt, 1) for gt in tbloc]
        dt["ocao"] = ocao + 1
        dt["nhieuchung"] = round(nhieuchung, 3)
        if bamtrong:
            ngtrong = float(self.model.get("empty_gate_pf", 0.22))
            ngtong = float(self.model.get("empty_sum_pf", ngtrong * 1.2))
            if dt["max_dpf"] < ngtrong or (dt["max_dpf"] < ngtrong * 1.3 and dt["tong_dpf"] < ngtong):
                for i in range(12):
                    self.c0[i] += 0.08 * (cmoi[i] - self.c0[i])
        return dt

    def phanloai(self, somau=5, bamtrong=True):
        dt = self.docdt(somau=somau, bamtrong=bamtrong)
        ngtrong = float(self.model.get("empty_gate_pf", 0.22))
        ngtong = float(self.model.get("empty_sum_pf", ngtrong * 1.2))
        if dt["max_dpf"] < ngtrong or (dt["max_dpf"] < ngtrong * 1.3 and dt["tong_dpf"] < ngtong):
            dt["nhan"] = "trong"
            dt["ten"] = tennhom["trong"]
            dt["tincay"] = 1.0
            dt["danap"] = self.danapmodel
            return dt
        vec = taovec(dt)
        nhantot = None
        diemtot = 1e30
        bangdiem = {}
        for nhan, ts in self.model["classes"].items():
            mu = ts["mu"]
            std = ts["std"]
            diem = 0.0
            for j in range(4):
                z = (vec[j] - mu[j]) / std[j]
                diem += z * z + 2.0 * math.log(std[j])
            bangdiem[nhan] = diem
            if diem < diemtot:
                diemtot = diem
                nhantot = nhan
        tongw = 0.0
        for diem in bangdiem.values():
            hieu = -0.5 * (diem - diemtot)
            if hieu > -50.0:
                tongw += math.exp(hieu)
        dt["nhan"] = nhantot
        dt["ten"] = tennhom.get(nhantot, nhantot)
        dt["tincay"] = round(1.0 / (tongw or 1.0), 3)
        dt["danap"] = self.danapmodel
        return dt
