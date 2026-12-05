import time
from machine import Pin


# main
class pir:
    def __init__(self, chan=11, tgian_ms=150):
        self.so_chan = int(chan)
        self.tgian_ms = int(tgian_ms)
        self.dang_bat = True
        self.moc_ms = None
        self.da_chot = False
        self.chan = Pin(self.so_chan, Pin.IN)
        self.ngat1()

    def ngat(self, chan):
        if not self.dang_bat:
            return
        if chan.value():
            self.da_chot = True
            if self.moc_ms is None:
                self.moc_ms = time.ticks_ms()
        else:
            self.moc_ms = None

    def ngat1(self):
        self.chan.irq(trigger=Pin.IRQ_RISING | Pin.IRQ_FALLING, handler=self.ngat)

    def bat(self):
        self.dang_bat = True
        self.da_chot = False
        self.moc_ms = None
        self.ngat1()

    def tat(self):
        self.dang_bat = False
        self.da_chot = False
        self.moc_ms = None
        self.chan.irq(handler=None)

    def xoa(self):
        self.da_chot = False

    def detect(self, luc_nay=None, xoa_chot=False):
        if not self.dang_bat:
            return False
        nay = time.ticks_ms() if luc_nay is None else luc_nay
        if self.chan.value():
            if self.moc_ms is None:
                self.moc_ms = nay
            on_dinh = time.ticks_diff(nay, self.moc_ms) >= self.tgian_ms
        else:
            self.moc_ms = None
            on_dinh = False
        if xoa_chot and self.da_chot:
            self.da_chot = False
            return True
        return on_dinh

    def check(self):
        gt = 1 if self.chan.value() else 0
        return True, "gp{}={}".format(self.so_chan, gt)
