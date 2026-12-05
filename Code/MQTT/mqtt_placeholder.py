import time


# main
class mqtt:
    def __init__(self, nhay_ms=350):
        self.tt = "disconnected"
        self.nhay_ms = int(nhay_ms)
        self.buoc = 0
        self.mocnhay = time.ticks_ms()
        self.mocdung = None

    def ketnoi(self, tgian_ms=2500, lucnay=None):
        nay = time.ticks_ms() if lucnay is None else lucnay
        self.tt = "connecting"
        self.buoc = 0
        self.mocnhay = nay
        self.mocdung = nay + int(tgian_ms) if tgian_ms else None

    def capnhat(self, lucnay=None):
        nay = time.ticks_ms() if lucnay is None else lucnay
        if self.tt == "connecting":
            if time.ticks_diff(nay, self.mocnhay) >= self.nhay_ms:
                self.mocnhay = nay
                self.buoc = (self.buoc + 1) % 4
            if self.mocdung is not None and time.ticks_diff(nay, self.mocdung) >= 0:
                self.tt = "disconnected"
                self.mocdung = None
        return self.tt, self.buoc

    def guirac(self, loai, kl_g, tong_g):
        return False

    def guilockdown(self, thongke):
        return False
