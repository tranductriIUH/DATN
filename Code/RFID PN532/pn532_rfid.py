import json
import os
import time
from machine import Pin, UART

dsngan_md = ("organic", "plastic", "metal")
tepthe_md = "rfid_cards.json"

guipn = 0xD4
nhanpn = 0xD5
cmdfw = 0x02
cmdsam = 0x14
cmdrf = 0x32
cmdquet = 0x4A


def cotep(duongdan):
    if "/" in duongdan:
        thumuc, tentep = duongdan.rsplit("/", 1)
        if thumuc not in os.listdir():
            return False
        return tentep in os.listdir(thumuc)
    return duongdan in os.listdir()


def taokhung(dl):
    than = bytes([guipn]) + bytes(dl)
    dai = len(than)
    ktdai = (-dai) & 0xFF
    ktdl = (-sum(than)) & 0xFF
    return bytes([0x00, 0x00, 0xFF, dai, ktdai]) + than + bytes([ktdl, 0x00])


def doiuid(mang):
    return ":".join("{:02X}".format(gt) for gt in mang)


def tachuid(dl):
    if not dl or dl[0] < 1 or len(dl) < 6:
        return None
    daiuid = dl[5]
    if daiuid == 0 or len(dl) < 6 + daiuid:
        return None
    return doiuid(dl[6 : 6 + daiuid])


class pn532:
    def __init__(self, uart=None, id=0, tx=0, rx=1, baud=115_200):
        self.uart = uart if uart is not None else UART(int(id), baudrate=int(baud), tx=Pin(int(tx)), rx=Pin(int(rx)))
        self.fw = None

    def xoadem(self):
        while self.uart.any():
            self.uart.read()

    def docbyte(self, sobyte, timeout):
        dem = bytearray()
        moc = time.ticks_ms()
        while len(dem) < sobyte:
            if self.uart.any():
                manh = self.uart.read(sobyte - len(dem))
                if manh:
                    dem.extend(manh)
                    continue
            if time.ticks_diff(time.ticks_ms(), moc) > timeout:
                return None
            time.sleep_ms(1)
        return bytes(dem)

    def dockhung(self, timeout=200):
        moc = time.ticks_ms()
        truoc = -1
        while True:
            if self.uart.any():
                dl = self.uart.read(1)
                if dl:
                    ht = dl[0]
                    if truoc == 0x00 and ht == 0xFF:
                        break
                    truoc = ht
                    continue
            if time.ticks_diff(time.ticks_ms(), moc) > timeout:
                return None
            time.sleep_ms(1)

        conlai = max(20, timeout - time.ticks_diff(time.ticks_ms(), moc))
        dau = self.docbyte(2, conlai)
        if dau is None:
            return None
        dai, ktdai = dau[0], dau[1]
        if dai == 0x00 and ktdai == 0xFF:
            self.docbyte(1, 20)
            return ("ack", b"")
        if dai == 0xFF and ktdai == 0x00:
            self.docbyte(1, 20)
            return ("nack", b"")
        if ((dai + ktdai) & 0xFF) != 0:
            return None

        conlai = max(20, timeout - time.ticks_diff(time.ticks_ms(), moc))
        duoi = self.docbyte(dai + 2, conlai)
        if duoi is None:
            return None
        than = duoi[:dai]
        ktdl = duoi[dai]
        if ((sum(than) + ktdl) & 0xFF) != 0:
            return None
        return ("data", than)

    def guilenh(self, dl, timeout=250, danhthuc=False):
        malenh = dl[0]
        self.xoadem()
        khung = taokhung(dl)
        if danhthuc:
            khung = b"\x55\x55" + (b"\x00" * 14) + khung
        self.uart.write(khung)

        ack = self.dockhung(timeout=120)
        if ack is None or ack[0] != "ack":
            return None
        phanhoi = self.dockhung(timeout=timeout)
        if phanhoi is None or phanhoi[0] != "data":
            return None
        than = phanhoi[1]
        if len(than) < 2 or than[0] != nhanpn or than[1] != ((malenh + 1) & 0xFF):
            return None
        return than[2:]

    def init(self, lanthu=0x05):
        sam = None
        for _ in range(2):
            sam = self.guilenh(bytes([cmdsam, 0x01, 0x14, 0x01]), timeout=250, danhthuc=True)
            if sam is not None:
                break
            time.sleep_ms(30)
        if sam is None:
            self.fw = None
            return None
        kqfw = self.guilenh(bytes([cmdfw]), timeout=250)
        if kqfw is None or len(kqfw) < 4:
            self.fw = None
            return None
        self.fw = (kqfw[0], kqfw[1], kqfw[2], kqfw[3])
        self.guilenh(bytes([cmdrf, 0x05, 0xFF, 0x01, lanthu & 0xFF]), timeout=250)
        return self.fw

    def docuid(self, timeout=180):
        phanhoi = self.guilenh(bytes([cmdquet, 0x01, 0x00]), timeout=timeout)
        if phanhoi is None:
            return None
        return tachuid(phanhoi)


# main
class rfid:
    def __init__(self, daudoc=None, dsngan=dsngan_md, tepthe=tepthe_md, tuinit=True):
        self.daudoc = daudoc if daudoc is not None else pn532()
        self.dsngan = tuple(dsngan)
        self.tepthe = tepthe
        self.bangthe = {}
        self.napthe()
        if tuinit:
            self.daudoc.init()

    def napthe(self):
        if cotep(self.tepthe):
            with open(self.tepthe, "r") as tep:
                dl = json.load(tep)
            if isinstance(dl, dict):
                self.bangthe = {str(k).upper(): str(v) for k, v in dl.items()}
                return True
        self.bangthe = {}
        return False

    def detect(self):
        uid = self.daudoc.docuid()
        if uid is None:
            return None
        ngan = self.bangthe.get(uid)
        return {"uid": uid, "ngan": ngan, "hople": ngan is not None}
