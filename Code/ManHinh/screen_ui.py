import network
from ili9341 import ili9341, rgb565
from logos_data import logo_fet, logo_iuh

trang = rgb565(255, 255, 255)
nenthanh = rgb565(241, 245, 249)
kengang = rgb565(203, 213, 225)
mauchu = rgb565(15, 23, 42)
maumo = rgb565(100, 116, 139)
xanhdam = rgb565(29, 62, 138)
xanhla = rgb565(22, 163, 74)
maucam = rgb565(217, 119, 6)
maudo = rgb565(220, 38, 38)
mauxam = rgb565(148, 163, 184)

maurac = {
    "huu_co": ("RÁC HỮU CƠ", rgb565(21, 128, 61)),
    "vo_co": ("RÁC VÔ CƠ", rgb565(234, 88, 12)),
    "kim_loai": ("RÁC KIM LOẠI", rgb565(3, 105, 161)),
}

font5x7 = {
    " ": (0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00),
    "-": (0x00, 0x00, 0x00, 0x1F, 0x00, 0x00, 0x00),
    ".": (0x00, 0x00, 0x00, 0x00, 0x00, 0x06, 0x06),
    ":": (0x00, 0x06, 0x06, 0x00, 0x06, 0x06, 0x00),
    "%": (0x19, 0x1A, 0x02, 0x04, 0x08, 0x0B, 0x13),
    "/": (0x01, 0x02, 0x02, 0x04, 0x08, 0x08, 0x10),
    "(": (0x02, 0x04, 0x08, 0x08, 0x08, 0x04, 0x02),
    ")": (0x08, 0x04, 0x02, 0x02, 0x02, 0x04, 0x08),
    "0": (0x0E, 0x11, 0x13, 0x15, 0x19, 0x11, 0x0E),
    "1": (0x04, 0x0C, 0x04, 0x04, 0x04, 0x04, 0x0E),
    "2": (0x0E, 0x11, 0x01, 0x06, 0x08, 0x10, 0x1F),
    "3": (0x1E, 0x01, 0x01, 0x0E, 0x01, 0x01, 0x1E),
    "4": (0x02, 0x06, 0x0A, 0x12, 0x1F, 0x02, 0x02),
    "5": (0x1F, 0x10, 0x1E, 0x01, 0x01, 0x11, 0x0E),
    "6": (0x06, 0x08, 0x10, 0x1E, 0x11, 0x11, 0x0E),
    "7": (0x1F, 0x01, 0x02, 0x04, 0x08, 0x08, 0x08),
    "8": (0x0E, 0x11, 0x11, 0x0E, 0x11, 0x11, 0x0E),
    "9": (0x0E, 0x11, 0x11, 0x0F, 0x01, 0x02, 0x0C),
    "A": (0x0E, 0x11, 0x11, 0x1F, 0x11, 0x11, 0x11),
    "B": (0x1E, 0x11, 0x11, 0x1E, 0x11, 0x11, 0x1E),
    "C": (0x0E, 0x11, 0x10, 0x10, 0x10, 0x11, 0x0E),
    "D": (0x1C, 0x12, 0x11, 0x11, 0x11, 0x12, 0x1C),
    "Đ": (0x1C, 0x12, 0x11, 0x1F, 0x11, 0x12, 0x1C),
    "E": (0x1F, 0x10, 0x10, 0x1E, 0x10, 0x10, 0x1F),
    "F": (0x1F, 0x10, 0x10, 0x1E, 0x10, 0x10, 0x10),
    "G": (0x0E, 0x11, 0x10, 0x17, 0x11, 0x11, 0x0F),
    "H": (0x11, 0x11, 0x11, 0x1F, 0x11, 0x11, 0x11),
    "I": (0x0E, 0x04, 0x04, 0x04, 0x04, 0x04, 0x0E),
    "J": (0x07, 0x02, 0x02, 0x02, 0x12, 0x12, 0x0C),
    "K": (0x11, 0x12, 0x14, 0x18, 0x14, 0x12, 0x11),
    "L": (0x10, 0x10, 0x10, 0x10, 0x10, 0x10, 0x1F),
    "M": (0x11, 0x1B, 0x15, 0x15, 0x11, 0x11, 0x11),
    "N": (0x11, 0x19, 0x15, 0x13, 0x11, 0x11, 0x11),
    "O": (0x0E, 0x11, 0x11, 0x11, 0x11, 0x11, 0x0E),
    "Ơ": (0x0D, 0x13, 0x12, 0x12, 0x12, 0x12, 0x0C),
    "P": (0x1E, 0x11, 0x11, 0x1E, 0x10, 0x10, 0x10),
    "Q": (0x0E, 0x11, 0x11, 0x11, 0x15, 0x12, 0x0D),
    "R": (0x1E, 0x11, 0x11, 0x1E, 0x14, 0x12, 0x11),
    "S": (0x0F, 0x10, 0x10, 0x0E, 0x01, 0x01, 0x1E),
    "T": (0x1F, 0x04, 0x04, 0x04, 0x04, 0x04, 0x04),
    "U": (0x11, 0x11, 0x11, 0x11, 0x11, 0x11, 0x0E),
    "Ư": (0x13, 0x12, 0x12, 0x12, 0x12, 0x12, 0x0C),
    "V": (0x11, 0x11, 0x11, 0x11, 0x11, 0x0A, 0x04),
    "W": (0x11, 0x11, 0x11, 0x15, 0x15, 0x1B, 0x11),
    "X": (0x11, 0x11, 0x0A, 0x04, 0x0A, 0x11, 0x11),
    "Y": (0x11, 0x11, 0x0A, 0x04, 0x04, 0x04, 0x04),
    "Z": (0x1F, 0x01, 0x02, 0x04, 0x08, 0x10, 0x1F),
    "g": (0x00, 0x00, 0x0F, 0x11, 0x0F, 0x01, 0x0E),
    "k": (0x10, 0x10, 0x12, 0x14, 0x18, 0x14, 0x12),
    "o": (0x00, 0x00, 0x0E, 0x11, 0x11, 0x11, 0x0E),
    "t": (0x04, 0x04, 0x0E, 0x04, 0x04, 0x05, 0x02),
}

dautren = {
    "sac": (0x02, 0x04),
    "huyen": (0x08, 0x04),
    "nga": (0x0A, 0x14),
    "hoi": (0x06, 0x04),
    "mu": (0x04, 0x0A),
    "musac": (0x05, 0x0A),
    "muhuyen": (0x14, 0x0A),
    "muhoi": (0x06, 0x0A),
    "trang": (0x0A, 0x04),
    "trangsac": (0x0B, 0x04),
}

chuviet = {
    "Á": ("A", "sac", False), "À": ("A", "huyen", False), "Ả": ("A", "hoi", False),
    "Ã": ("A", "nga", False), "Ạ": ("A", None, True),
    "Â": ("A", "mu", False), "Ấ": ("A", "musac", False), "Ầ": ("A", "muhuyen", False),
    "Ẩ": ("A", "muhoi", False), "Ậ": ("A", "mu", True),
    "Ă": ("A", "trang", False), "Ắ": ("A", "trangsac", False),
    "Ặ": ("A", "trang", True),
    "É": ("E", "sac", False), "È": ("E", "huyen", False), "Ẻ": ("E", "hoi", False),
    "Ẽ": ("E", "nga", False), "Ẹ": ("E", None, True),
    "Ê": ("E", "mu", False), "Ế": ("E", "musac", False), "Ề": ("E", "muhuyen", False),
    "Ể": ("E", "muhoi", False), "Ệ": ("E", "mu", True),
    "Í": ("I", "sac", False), "Ì": ("I", "huyen", False), "Ị": ("I", None, True),
    "Ó": ("O", "sac", False), "Ò": ("O", "huyen", False), "Ỏ": ("O", "hoi", False),
    "Õ": ("O", "nga", False), "Ọ": ("O", None, True),
    "Ô": ("O", "mu", False), "Ố": ("O", "musac", False), "Ồ": ("O", "muhuyen", False),
    "Ổ": ("O", "muhoi", False), "Ộ": ("O", "mu", True),
    "Ớ": ("Ơ", "sac", False), "Ờ": ("Ơ", "huyen", False), "Ở": ("Ơ", "hoi", False),
    "Ỡ": ("Ơ", "nga", False), "Ợ": ("Ơ", None, True),
    "Ú": ("U", "sac", False), "Ù": ("U", "huyen", False), "Ủ": ("U", "hoi", False),
    "Ũ": ("U", "nga", False), "Ụ": ("U", None, True),
    "Ứ": ("Ư", "sac", False), "Ừ": ("Ư", "huyen", False), "Ử": ("Ư", "hoi", False),
    "Ữ": ("Ư", "nga", False), "Ự": ("Ư", None, True),
    "Ý": ("Y", "sac", False), "Ỳ": ("Y", "huyen", False),
    "Ỷ": ("Y", "hoi", False), "Ỹ": ("Y", "nga", False), "Ỵ": ("Y", None, True),
}

iconwifi = (
    "....###########....",
    "..###############..",
    ".####.........####.",
    "##...............##",
    "....###########....",
    "...#############...",
    "..##...........##..",
    "......#######......",
    ".....#########.....",
    "....##.......##....",
    "........###........",
    ".......#####.......",
    ".......#####.......",
    "........###........",
)


def checkwifi():
    mang = network.WLAN(network.STA_IF)
    return bool(mang.active() and mang.isconnected())


def fmtkl(kl_g):
    if kl_g is None:
        return "--- g"
    gt = float(kl_g)
    if gt < 0.0:
        gt = 0.0
    if gt >= 1000.0:
        return "{:.2f} kg".format(gt / 1000.0)
    return "{:.1f} g".format(gt)


# main
class manhinh:
    caothanh = 36

    def __init__(self, tft=None, xoay=1, pin=None):
        self.tft = tft if tft is not None else ili9341(xoay=xoay)
        self.pin = pin
        self.rong = self.tft.rong
        self.cao = self.tft.cao
        self.bocuc()

    def bocuc(self):
        self.tft.tonen(trang)
        self.tft.tohcn(0, 0, self.rong, self.caothanh, nenthanh)
        self.tft.kengang(0, self.caothanh, self.rong, kengang)
        self.ttwifi = None
        self.khoamqtt = None
        self.khoapin = None
        self.chedo = None
        self.nhanht = None
        self.chuoikl = None
        self.sodem = None
        self.chuoiquet = None

    def hangchu(self, kt):
        if kt in chuviet:
            goc, dau, cham = chuviet[kt]
        else:
            goc = kt if kt in font5x7 else kt.upper()
            dau = None
            cham = False
        than = font5x7.get(goc, font5x7[" "])
        tren = dautren[dau] if dau else (0, 0)
        return (tren[0], tren[1], 0) + than + (0x04 if cham else 0,)

    def cochu(self, tile, cach):
        if tile == 1.5:
            cot = (2, 1, 2, 1, 2)
            hang = (2, 1, 1, 2, 2, 1, 2, 1, 2, 2, 2)
            kc = 2 if cach is None else int(cach)
            return cot, hang, kc
        hs = int(tile)
        kc = hs if cach is None else int(cach)
        return (hs, hs, hs, hs, hs), (hs,) * 11, kc

    def vechu(self, x, y, chu, mau, nen=trang, tile=1, cach=None):
        cot, hang, kc = self.cochu(tile, cach)
        rongkt = sum(cot) + kc
        caokt = sum(hang)
        mc, mt = (mau >> 8) & 0xFF, mau & 0xFF
        nc, nt = (nen >> 8) & 0xFF, nen & 0xFF
        dem = bytearray(rongkt * caokt * 2)
        vtx = int(x)
        for kt in chu:
            cachang = self.hangchu(kt)
            vt = 0
            for ih, gth in enumerate(cachang):
                for _ in range(hang[ih]):
                    for ic in range(5):
                        bat = (gth >> (4 - ic)) & 1
                        bc = mc if bat else nc
                        bt = mt if bat else nt
                        for _ in range(cot[ic]):
                            dem[vt] = bc
                            dem[vt + 1] = bt
                            vt += 2
                    for _ in range(kc):
                        dem[vt] = nc
                        dem[vt + 1] = nt
                        vt += 2
            self.tft.daydem(vtx, int(y), rongkt, caokt, dem)
            vtx += rongkt

    def vegiua(self, y, chu, mau, nen=trang, tile=1, vx=0, vrong=None, cach=None):
        cot, _, kc = self.cochu(tile, cach)
        rv = self.rong if vrong is None else vrong
        rchu = len(chu) * (sum(cot) + kc) - kc
        x = vx + max(0, (rv - rchu) // 2)
        self.vechu(x, y, chu, mau, nen=nen, tile=tile, cach=kc)

    def vewifi(self, coketnoi):
        coketnoi = bool(coketnoi)
        if self.ttwifi == coketnoi:
            return
        self.ttwifi = coketnoi
        ox, oy, rong, cao = 10, 6, 23, 22
        mausong = xanhla if coketnoi else mauxam
        nc, nt = (nenthanh >> 8) & 0xFF, nenthanh & 0xFF
        sc, st = (mausong >> 8) & 0xFF, mausong & 0xFF
        dc, dt = (maudo >> 8) & 0xFF, maudo & 0xFF
        dem = bytearray(rong * cao * 2)
        for i in range(0, len(dem), 2):
            dem[i] = nc
            dem[i + 1] = nt
        for ih, hang in enumerate(iconwifi):
            py = 4 + ih
            for ic, diem in enumerate(hang):
                if diem == "#":
                    vt = (py * rong + (2 + ic)) * 2
                    dem[vt] = sc
                    dem[vt + 1] = st
        if not coketnoi:
            for b in range(20):
                px = 1 + b
                py = 1 + b
                for dx in (0, 1):
                    if px + dx < rong and py < cao:
                        vt = (py * rong + px + dx) * 2
                        dem[vt] = dc
                        dem[vt + 1] = dt
        self.tft.daydem(ox, oy, rong, cao, dem)

    def vemqtt(self, tt="disconnected", buoc=0):
        tt = tt if tt in ("disconnected", "connecting", "connected") else "disconnected"
        sang = ((int(buoc) % 4) + 1) if tt == "connecting" else (4 if tt == "connected" else 0)
        khoa = (tt, sang)
        if self.khoamqtt == khoa:
            return
        self.khoamqtt = khoa
        ox, oy, rong, cao = 40, 6, 24, 22
        nc, nt = (nenthanh >> 8) & 0xFF, nenthanh & 0xFF
        xc, xt = (mauxam >> 8) & 0xFF, mauxam & 0xFF
        dc, dt = (maudo >> 8) & 0xFF, maudo & 0xFF
        mausang = xanhla if tt == "connected" else maucam
        sc, st = (mausang >> 8) & 0xFF, mausang & 0xFF
        dem = bytearray(rong * cao * 2)
        for i in range(0, len(dem), 2):
            dem[i] = nc
            dem[i + 1] = nt
        caccot = ((1, 5), (7, 9), (13, 13), (19, 17))
        for i, (cx, ch) in enumerate(caccot):
            dangsang = i < sang
            bc = sc if dangsang else xc
            bt = st if dangsang else xt
            for py in range(20 - ch, 20):
                hangoff = py * rong
                for px in range(cx, cx + 4):
                    vt = (hangoff + px) * 2
                    dem[vt] = bc
                    dem[vt + 1] = bt
        if tt == "disconnected":
            for b in range(20):
                px = 2 + b
                py = 1 + b
                for dx in (0, 1):
                    if px + dx < rong and py < cao:
                        vt = (py * rong + px + dx) * 2
                        dem[vt] = dc
                        dem[vt + 1] = dt
        self.tft.daydem(ox, oy, rong, cao, dem)

    def vepin(self, pt, ap=None):
        ptchuan = None if pt is None else max(0, min(100, int(round(pt))))
        khoa = (ptchuan, None if ap is None else round(ap, 1))
        if self.khoapin == khoa:
            return
        self.khoapin = khoa
        self.tft.tohcn(196, 2, 122, 32, nenthanh)
        bx, by, bw, bh = 272, 9, 34, 18
        self.tft.vekhung(bx, by, bw, bh, mauchu, day=2)
        self.tft.tohcn(bx + 2, by + 2, bw - 4, bh - 4, trang)
        self.tft.tohcn(bx + bw, by + 5, 3, 8, mauchu)
        if ptchuan is None:
            chuoii = "--%"
        else:
            if ptchuan > 50:
                maumuc = xanhla
            elif ptchuan > 20:
                maumuc = maucam
            else:
                maumuc = maudo
            rtrong = int(((bw - 6) * ptchuan) / 100)
            if ptchuan > 0 and rtrong < 2:
                rtrong = 2
            if rtrong > 0:
                self.tft.tohcn(bx + 3, by + 3, rtrong, bh - 6, maumuc)
            chuoii = "{}%".format(ptchuan)
        rchu = len(chuoii) * 12
        self.vechu(bx - rchu - 6, 5, chuoii, mauchu, nen=nenthanh, tile=2)

    def capnhatbar(self, cowifi=None, ptpin=None, appin=None, ttmqtt=None, buocmqtt=0):
        if cowifi is None:
            cowifi = checkwifi()
        self.vewifi(cowifi)
        if ttmqtt is not None:
            self.vemqtt(ttmqtt, buoc=buocmqtt)
        if ptpin is None and self.pin is not None:
            ptpin, appin = self.pin.doc()
        self.vepin(ptpin, appin)

    def xoachinh(self):
        self.tft.tohcn(0, self.caothanh + 1, self.rong, self.cao - self.caothanh - 1, trang)

    def hiengioithieu(self):
        if self.chedo == "gioithieu":
            return
        self.chedo = "gioithieu"
        self.nhanht = None
        self.chuoikl = None
        self.sodem = None
        self.xoachinh()
        self.vegiua(40, "THÙNG RÁC", xanhdam, nen=trang, tile=3, cach=2)
        self.vegiua(75, "THÔNG MINH", xanhdam, nen=trang, tile=3, cach=2)
        self.tft.tohcn(44, 113, 116, 3, xanhdam)
        self.tft.tohcn(160, 113, 116, 3, rgb565(247, 181, 25))
        self.vegiua(126, "GVHD: TS. HUỲNH MINH NGỌC", mauchu, nen=trang, tile=2, cach=1)
        self.vegiua(162, "TRẦN ĐỨC TRÍ", xanhdam, nen=trang, tile=1.5, cach=2)
        self.vegiua(192, "CAO PHẠM ĐỨC HIỆP", xanhdam, nen=trang, tile=1.5, cach=2)

    def hiencho(self):
        if self.chedo == "cho":
            return
        self.chedo = "cho"
        self.nhanht = None
        self.chuoikl = None
        self.sodem = None
        self.xoachinh()
        ylogo = 50
        self.tft.veanh(62, ylogo, logo_iuh)
        self.tft.tohcn(158, ylogo + 8, 2, 76, xanhdam)
        self.tft.tohcn(160, ylogo + 8, 2, 76, rgb565(247, 181, 25))
        self.tft.veanh(177, ylogo, logo_fet)
        self.vegiua(156, "ĐH CÔNG NGHIỆP TP.HCM", xanhdam, nen=trang, tile=2, cach=1)
        self.vegiua(184, "KHOA CÔNG NGHỆ ĐIỆN TỬ", maudo, nen=trang, tile=2, cach=1)
        self.vegiua(214, "SMART BIN IoT - FET IUH", maumo, nen=trang, tile=1, cach=1)

    def hiennapmo(self):
        if self.chedo == "napmo":
            return
        self.chedo = "napmo"
        self.nhanht = None
        self.chuoikl = None
        self.sodem = None
        self.xoachinh()
        self.vegiua(76, "NẮP ĐANG MỞ", xanhla, nen=trang, tile=3, cach=2)
        self.vegiua(132, "VUI LÒNG BỎ RÁC VÀO", mauchu, nen=trang, tile=2, cach=1)

    def hiendemnguoc(self, sogiay):
        giay = max(0, int(sogiay))
        if self.chedo != "demnguoc":
            self.chedo = "demnguoc"
            self.nhanht = None
            self.chuoikl = None
            self.sodem = None
            self.xoachinh()
            self.vegiua(66, "NẮP SẼ ĐÓNG SAU", maucam, nen=trang, tile=2, cach=1)
        if self.sodem != giay:
            self.sodem = giay
            self.tft.tohcn(30, 114, 260, 56, trang)
            self.vegiua(116, "{} GIÂY".format(giay), mauchu, nen=trang, tile=4, cach=2)

    def hiennapdong(self):
        if self.chedo == "napdong":
            return
        self.chedo = "napdong"
        self.nhanht = None
        self.chuoikl = None
        self.sodem = None
        self.xoachinh()
        self.vegiua(104, "NẮP ĐANG ĐÓNG", maudo, nen=trang, tile=3, cach=2)

    def hienrac(self, loai, kl_g=None):
        tieude, maunhan = maurac.get(loai, (str(loai).upper(), xanhdam))
        chuoican = fmtkl(kl_g)
        if self.chedo != "phanloai" or self.nhanht != loai:
            self.chedo = "phanloai"
            self.nhanht = loai
            self.chuoikl = None
            self.sodem = None
            self.xoachinh()
            self.vegiua(52, "LOẠI RÁC PHÂN LOẠI", maumo, nen=trang, tile=1, cach=1)
            self.vegiua(82, tieude, maunhan, nen=trang, tile=3, cach=2)
            self.vegiua(142, "KHỐI LƯỢNG", maumo, nen=trang, tile=1, cach=1)
        if self.chuoikl != chuoican:
            self.chuoikl = chuoican
            self.tft.tohcn(20, 162, 280, 52, trang)
            self.vegiua(164, chuoican, mauchu, nen=trang, tile=4, cach=2)

    def hienquetld(self, daquet=0, tong=3):
        tiendo = "ĐÃ QUÉT {}/{} NGĂN".format(int(daquet), int(tong))
        if self.chedo != "ldquet":
            self.chedo = "ldquet"
            self.nhanht = None
            self.chuoikl = None
            self.sodem = None
            self.chuoiquet = None
            self.xoachinh()
            self.vegiua(58, "CHẾ ĐỘ KIỂM TRA", xanhdam, nen=trang, tile=2, cach=1)
            self.vegiua(96, "ĐANG QUÉT MỨC RÁC", maucam, nen=trang, tile=2, cach=1)
            self.vegiua(192, "VUI LÒNG ĐỢI", maumo, nen=trang, tile=1.5, cach=2)
        if self.chuoiquet != tiendo:
            self.chuoiquet = tiendo
            self.tft.tohcn(20, 138, 280, 32, trang)
            self.vegiua(140, tiendo, mauchu, nen=trang, tile=2, cach=1)

    def hien3ngan(self, thongke):
        self.chedo = "ld3ngan"
        self.nhanht = None
        self.chuoikl = None
        self.sodem = None
        self.chuoiquet = None
        self.xoachinh()
        self.vegiua(42, "TRẠNG THÁI 3 NGĂN RÁC", xanhdam, nen=trang, tile=1.5, cach=1)
        thutu = (
            ("huu_co", "HỮU CƠ", rgb565(21, 128, 61)),
            ("vo_co", "VÔ CƠ", rgb565(234, 88, 12)),
            ("kim_loai", "KIM LOẠI", rgb565(3, 105, 161)),
        )
        rongcot = 100
        for i, (khoa, ten, maungan) in enumerate(thutu):
            vtcot = 10 + i * rongcot
            tt = thongke.get(khoa, {}) if thongke else {}
            mucday = tt.get("mucday")
            kl = tt.get("kl_g", 0.0)
            self.vegiua(66, ten, maungan, nen=trang, tile=1, vx=vtcot, vrong=rongcot, cach=1)
            kx, ky, kr, kc = vtcot + 20, 86, 60, 84
            self.tft.vekhung(kx, ky, kr, kc, mauchu, day=2)
            tx, ty, tr, tc = kx + 3, ky + 3, kr - 6, kc - 6
            if mucday is not None:
                pt = max(0.0, min(100.0, float(mucday)))
                caoto = int(round((tc * pt) / 100.0))
                if pt > 0.0 and caoto < 2:
                    caoto = 2
                mauto = maudo if pt >= 85.0 else maungan
                if caoto > 0:
                    self.tft.tohcn(tx, ty + tc - caoto, tr, caoto, mauto)
                chuoipt = "{}%".format(int(round(pt)))
                mauso = maudo if pt >= 85.0 else mauchu
            else:
                chuoipt = "--%"
                mauso = maumo
            self.vegiua(176, chuoipt, mauso, nen=trang, tile=2, vx=vtcot, vrong=rongcot, cach=1)
            self.vegiua(206, fmtkl(kl), xanhdam, nen=trang, tile=1.5, vx=vtcot, vrong=rongcot, cach=1)
