import time
from machine import I2C, Pin


def us_tick(us):
    us = max(500, min(2500, int(us)))
    return int((us / 20000.0) * 4096)


# main
class servo:
    def __init__(
        self,
        i2c=None,
        sda=6,
        scl=7,
        addr=0x40,
        freq=100_000,
        knap=13,
        dongnap=1944,
        monap=500,
        kkhay=14,
        khayngang=1611,
        khaydo=500,
        batj3=False,
        kj3=15,
        khoaj3=1000,
        moj3=500,
        buoc=11,
        tre_ms=25,
    ):
        self.addr = addr
        self.buoc = max(1, int(buoc))
        self.tre_ms = max(0, int(tre_ms))
        self.knap = int(knap)
        self.xungdong = int(dongnap)
        self.xungmo = int(monap)
        self.kkhay = int(kkhay)
        self.xungngang = int(khayngang)
        self.xungdo = int(khaydo)
        self.batj3 = bool(batj3)
        self.kj3 = int(kj3)
        self.xungkhoa = int(khoaj3)
        self.xungmoj3 = int(moj3)
        self.i2c = i2c if i2c is not None else I2C(1, sda=Pin(sda), scl=Pin(scl), freq=freq)
        self.xunght = {
            self.knap: self.xungdong,
            self.kkhay: self.xungngang,
            self.kj3: self.xungkhoa,
        }
        self.napmo = False
        self.khaydo = False
        self.chotkhoa = self.batj3
        self.sansang = self.init()

    def init(self):
        if self.addr not in self.i2c.scan():
            return False
        self.i2c.writeto_mem(self.addr, 0x00, b"\x10")
        self.i2c.writeto_mem(self.addr, 0xFE, bytes([121]))
        self.i2c.writeto_mem(self.addr, 0x00, b"\xA0")
        self.i2c.writeto_mem(self.addr, 0x01, b"\x04")
        return True

    def datus(self, kenh, us):
        us = max(500, min(2500, int(us)))
        tick = us_tick(us)
        self.i2c.writeto_mem(self.addr, 0x06 + 4 * kenh, bytes([0, 0, tick & 0xFF, tick >> 8]))
        self.xunght[kenh] = us

    def quaymuot(self, kenh, dich, kt_huy=None, khibuoc=None):
        dich = max(500, min(2500, int(dich)))
        vitri = self.xunght.get(kenh, dich)
        if vitri == dich:
            self.datus(kenh, dich)
            return True
        delta = self.buoc if dich > vitri else -self.buoc
        while vitri != dich:
            if kt_huy is not None and kt_huy():
                return False
            tiep = vitri + delta
            if (delta > 0 and tiep > dich) or (delta < 0 and tiep < dich):
                tiep = dich
            self.datus(kenh, tiep)
            vitri = tiep
            if khibuoc is not None:
                khibuoc()
            if vitri != dich and self.tre_ms > 0:
                time.sleep_ms(self.tre_ms)
        return True

    def vegoc(self):
        self.datus(self.knap, self.xungdong)
        self.datus(self.kkhay, self.xungngang)
        if self.batj3:
            self.datus(self.kj3, self.xungkhoa)
            self.chotkhoa = True
        self.napmo = False
        self.khaydo = False
        time.sleep_ms(500)

    def mochot(self, khibuoc=None):
        if self.batj3:
            self.quaymuot(self.kj3, self.xungmoj3, khibuoc=khibuoc)
            time.sleep_ms(120)
            self.chotkhoa = False

    def khoachot(self, khibuoc=None):
        if self.batj3:
            self.quaymuot(self.kj3, self.xungkhoa, khibuoc=khibuoc)
            time.sleep_ms(120)
            self.chotkhoa = True

    def monap(self, khibuoc=None):
        self.quaymuot(self.knap, self.xungmo, khibuoc=khibuoc)
        self.napmo = True

    def dongnap(self, kt_huy=None, khibuoc=None):
        if not self.quaymuot(self.knap, self.xungdong, kt_huy=kt_huy, khibuoc=khibuoc):
            self.monap()
            return False
        self.napmo = False
        return True

    def dokhay(self, khibuoc=None):
        self.mochot(khibuoc=khibuoc)
        self.quaymuot(self.kkhay, self.xungdo, khibuoc=khibuoc)
        self.khaydo = True

    def nangkhay(self, khibuoc=None):
        self.quaymuot(self.kkhay, self.xungngang, khibuoc=khibuoc)
        self.khaydo = False
        self.khoachot(khibuoc=khibuoc)

    def ngu(self):
        ds = (self.knap, self.kkhay) + ((self.kj3,) if self.batj3 else ())
        for kenh in ds:
            self.i2c.writeto_mem(self.addr, 0x06 + 4 * kenh, b"\x00\x00\x00\x00")

    def check(self):
        if self.addr not in self.i2c.scan():
            return False, "khong thay pca9685"
        return True, "ok {}".format(hex(self.addr))
