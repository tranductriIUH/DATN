import struct
import time
from machine import Pin, SPI

gocxoay = (
    (0x48, 240, 320),
    (0x28, 320, 240),
    (0x88, 240, 320),
    (0xE8, 320, 240),
)

sodiem = 512


def rgb565(r, g, b):
    return ((r & 0xF8) << 8) | ((g & 0xFC) << 3) | (b >> 3)


# main
class ili9341:
    def __init__(self, spi=None, cs=17, dc=22, rst=21, bl=20, blthap=True, xoay=1, baud=24_000_000):
        self.blthap = bool(blthap)
        if spi is None:
            self.spi = SPI(0, baudrate=int(baud), polarity=0, phase=0, sck=Pin(18), mosi=Pin(19), miso=Pin(16))
        else:
            self.spi = spi
        self.cs = cs if hasattr(cs, "value") else Pin(int(cs), Pin.OUT, value=1)
        self.dc = dc if hasattr(dc, "value") else Pin(int(dc), Pin.OUT, value=0)
        self.rst = None if rst is False else (rst if hasattr(rst, "value") else Pin(int(rst), Pin.OUT, value=1))
        self.bl = None if bl is False else (bl if hasattr(bl, "value") else Pin(int(bl), Pin.OUT, value=1 if self.blthap else 0))
        self.dem = bytearray(sodiem * 2)
        self.vungnho = memoryview(self.dem)
        self.xoay = xoay % 4
        self.rong = gocxoay[self.xoay][1]
        self.cao = gocxoay[self.xoay][2]
        self.init()

    def lenh(self, ma, dl=None):
        self.cs.value(0)
        self.dc.value(0)
        self.spi.write(bytes((ma,)))
        if dl is not None:
            self.dc.value(1)
            self.spi.write(dl)
        self.cs.value(1)

    def dennen(self, bat):
        if self.bl is None:
            return
        muc = (0 if bat else 1) if self.blthap else (1 if bat else 0)
        self.bl.value(muc)

    def reset(self):
        if self.rst is not None:
            self.rst.value(1)
            time.sleep_ms(10)
            self.rst.value(0)
            time.sleep_ms(20)
            self.rst.value(1)
            time.sleep_ms(120)
        else:
            self.lenh(0x01)
            time.sleep_ms(120)

    def init(self):
        self.dennen(False)
        self.reset()
        self.lenh(0xEF, b"\x03\x80\x02")
        self.lenh(0xCF, b"\x00\xC1\x30")
        self.lenh(0xED, b"\x64\x03\x12\x81")
        self.lenh(0xE8, b"\x85\x00\x78")
        self.lenh(0xCB, b"\x39\x2C\x00\x34\x02")
        self.lenh(0xF7, b"\x20")
        self.lenh(0xEA, b"\x00\x00")
        self.lenh(0xC0, b"\x23")
        self.lenh(0xC1, b"\x10")
        self.lenh(0xC5, b"\x3E\x28")
        self.lenh(0xC7, b"\x86")
        self.lenh(0x3A, b"\x55")
        self.lenh(0xB1, b"\x00\x18")
        self.lenh(0xB6, b"\x08\x82\x27")
        self.lenh(0xF2, b"\x00")
        self.lenh(0x26, b"\x01")
        self.lenh(0xE0, b"\x0F\x31\x2B\x0C\x0E\x08\x4E\xF1\x37\x07\x10\x03\x0E\x09\x00")
        self.lenh(0xE1, b"\x00\x0E\x14\x03\x11\x07\x31\xC1\x48\x08\x0F\x0C\x31\x36\x0F")
        self.lenh(0x11)
        time.sleep_ms(120)
        self.datxoay(self.xoay)
        self.lenh(0x29)
        time.sleep_ms(20)
        self.dennen(True)

    def datxoay(self, xoay):
        self.xoay = xoay % 4
        ma, rong, cao = gocxoay[self.xoay]
        self.rong = rong
        self.cao = cao
        self.lenh(0x36, bytes((ma,)))

    def cuaso(self, x0, y0, x1, y1):
        self.lenh(0x2A, struct.pack(">HH", x0, x1))
        self.lenh(0x2B, struct.pack(">HH", y0, y1))
        self.lenh(0x2C)

    def tohcn(self, x, y, rong, cao, mau):
        if rong <= 0 or cao <= 0:
            return
        if x < 0:
            rong += x
            x = 0
        if y < 0:
            cao += y
            y = 0
        if x + rong > self.rong:
            rong = self.rong - x
        if y + cao > self.cao:
            cao = self.cao - y
        if rong <= 0 or cao <= 0:
            return
        cao_b = (mau >> 8) & 0xFF
        thap_b = mau & 0xFF
        tong = rong * cao
        luot = sodiem if tong > sodiem else tong
        dem = self.dem
        for i in range(0, luot * 2, 2):
            dem[i] = cao_b
            dem[i + 1] = thap_b
        self.cuaso(x, y, x + rong - 1, y + cao - 1)
        self.cs.value(0)
        self.dc.value(1)
        vn = self.vungnho
        while tong > 0:
            n = luot if tong >= luot else tong
            self.spi.write(vn[: n * 2])
            tong -= n
        self.cs.value(1)

    def tonen(self, mau):
        self.tohcn(0, 0, self.rong, self.cao, mau)

    def kengang(self, x, y, rong, mau):
        self.tohcn(x, y, rong, 1, mau)

    def vekhung(self, x, y, rong, cao, mau, day=1):
        if rong <= 0 or cao <= 0:
            return
        self.tohcn(x, y, rong, day, mau)
        self.tohcn(x, y + cao - day, rong, day, mau)
        self.tohcn(x, y, day, cao, mau)
        self.tohcn(x + rong - day, y, day, cao, mau)

    def daydem(self, x, y, rong, cao, dl):
        if rong <= 0 or cao <= 0 or x < 0 or y < 0 or x + rong > self.rong or y + cao > self.cao:
            return
        self.cuaso(x, y, x + rong - 1, y + cao - 1)
        self.cs.value(0)
        self.dc.value(1)
        self.spi.write(dl)
        self.cs.value(1)

    def veanh(self, x, y, anh):
        rong, cao, bangmau, mang = anh
        if x < 0 or y < 0 or x + rong > self.rong or y + cao > self.cao:
            return
        mcao = [(m >> 8) & 0xFF for m in bangmau]
        mthap = [m & 0xFF for m in bangmau]
        self.cuaso(x, y, x + rong - 1, y + cao - 1)
        self.cs.value(0)
        self.dc.value(1)
        dem = self.dem
        vn = self.vungnho
        maxb = sodiem * 2
        vt = 0
        for gt in mang:
            cm = gt >> 4
            lap = (gt & 0x0F) + 1
            bc = mcao[cm]
            bt = mthap[cm]
            for _ in range(lap):
                dem[vt] = bc
                dem[vt + 1] = bt
                vt += 2
                if vt >= maxb:
                    self.spi.write(vn[:vt])
                    vt = 0
        if vt > 0:
            self.spi.write(vn[:vt])
        self.cs.value(1)
