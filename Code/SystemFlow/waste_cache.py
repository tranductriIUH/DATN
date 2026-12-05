import config as cfg


# main
class bonho:
    def __init__(self):
        self.ngan = cfg.dsngan
        self.luot = {n: [] for n in self.ngan}
        self.mucday = {n: None for n in self.ngan}
        self.bancu = None
        self.chukyld_ms = cfg.ld_thuong_ms

    def ghirac(self, loai, kl_g):
        if loai not in self.luot:
            return 0.0
        gt = 0.0 if kl_g is None else max(0.0, round(float(kl_g), 1))
        self.luot[loai].append(gt)
        self.bancu = None
        self.chukyld_ms = cfg.ld_thuong_ms
        return self.tongg(loai)

    def tongg(self, loai):
        return round(sum(self.luot.get(loai, ())), 1)

    def capnhatday(self, loai, mucmoi):
        if loai not in self.mucday:
            return False
        muccu = self.mucday[loai]
        mucht = None if mucmoi is None else round(float(mucmoi), 1)
        self.mucday[loai] = mucht
        if muccu is not None and muccu >= cfg.resettu_pt and mucht is not None and mucht <= cfg.resetve_pt:
            self.luot[loai] = []
            return True
        return False

    def thongke(self):
        return {
            n: {"mucday": self.mucday[n], "kl_g": self.tongg(n), "soluot": len(self.luot[n])}
            for n in self.ngan
        }

    def khopban(self, bancu, banmoi):
        for n in self.ngan:
            mcu, gcu = bancu[n]
            mmoi, gmoi = banmoi[n]
            if (mcu is None) != (mmoi is None):
                return False
            if mcu is not None and abs(mmoi - mcu) > cfg.ld_saisopt:
                return False
            if abs(gmoi - gcu) > cfg.ld_saisog:
                return False
        return True

    def chotld(self, daquet):
        nganreset = [n for n in self.ngan if n in daquet and self.capnhatday(n, daquet[n])]
        banmoi = {n: (self.mucday[n], self.tongg(n)) for n in self.ngan}
        giong = self.bancu is not None and self.khopban(self.bancu, banmoi)
        self.bancu = banmoi
        self.chukyld_ms = cfg.ld_dai_ms if giong else cfg.ld_thuong_ms
        return self.thongke(), self.chukyld_ms, giong, nganreset
