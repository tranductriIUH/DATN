import time
from machine import Pin, time_pulse_us


def khoang_cach(kc, kc_rong, thung_cm=30.0):
    if kc is None or thung_cm <= 0:
        return None
    pt = ((float(kc_rong) - float(kc)) / float(thung_cm)) * 100.0
    return round(max(0.0, min(100.0, pt)), 1)


# main
class sieuam:
    def __init__(self, trig=2, echo=3, kc_rong_cm=45.0, thung_cm=30.0, het_gio_us=38_000, tre_ms=65):
        self.trig = Pin(int(trig), Pin.OUT)
        self.trig.value(0)
        self.echo = Pin(int(echo), Pin.IN)
        self.kc_rong_cm = float(kc_rong_cm)
        self.thung_cm = float(thung_cm)
        self.het_gio_us = int(het_gio_us)
        self.tre_ms = int(tre_ms)

    def doc_1lan(self):
        if self.echo.value():
            return None
        self.trig.value(0)
        time.sleep_us(5)
        self.trig.value(1)
        time.sleep_us(20)
        self.trig.value(0)
        tgian_us = time_pulse_us(self.echo, 1, self.het_gio_us)
        if not tgian_us or tgian_us <= 0:
            return None
        kc = (tgian_us * 0.0343) / 2.0
        return round(kc, 1) if 2.0 <= kc <= 400.0 else None

    def doc_cm(self, so_mau=5):
        ds = []
        for lan in range(so_mau):
            kc = self.doc_1lan()
            if kc is not None:
                ds.append(kc)
            if lan + 1 < so_mau and self.tre_ms > 0:
                time.sleep_ms(self.tre_ms)
        if not ds:
            return None
        ds.sort()
        return ds[len(ds) // 2]

    def doc_muc_day(self, so_mau=5):
        kc = self.doc_cm(so_mau=so_mau)
        if kc is None:
            return None, None
        return khoang_cach(kc, self.kc_rong_cm, self.thung_cm), kc

    def check(self):
        kc = self.doc_cm(so_mau=3)
        if kc is not None:
            return True, "{:.1f} cm".format(kc)
        return False, "timeout"
