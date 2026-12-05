from machine import ADC, Pin

chia_ap = (120_000.0 + 27_000.0) / 27_000.0

bang_pin = (
    (12.0, 0),
    (13.2, 10),
    (14.0, 20),
    (14.4, 30),
    (14.8, 45),
    (15.2, 60),
    (15.6, 75),
    (16.0, 88),
    (16.4, 95),
    (16.8, 100),
)


def ap_ra_mucpin(dien_ap):
    if dien_ap is None:
        return None
    ap = float(dien_ap)
    if ap <= bang_pin[0][0]:
        return 0
    if ap >= bang_pin[-1][0]:
        return 100
    for i in range(len(bang_pin) - 1):
        ap_dau, pt_dau = bang_pin[i]
        ap_cuoi, pt_cuoi = bang_pin[i + 1]
        if ap_dau <= ap <= ap_cuoi:
            return int(round(pt_dau + ((ap - ap_dau) / (ap_cuoi - ap_dau)) * (pt_cuoi - pt_dau)))
    return 0


# main
class cam_bien_pin:
    def __init__(self, chan_adc=28, ti_le=chia_ap, ap_min=5.0):
        self.ti_le = float(ti_le)
        self.ap_min = float(ap_min)
        self.adc = ADC(Pin(int(chan_adc)))

    def doc(self, so_mau=8):
        tong_ap = 0.0
        for _ in range(so_mau):
            tong_ap += (self.adc.read_u16() * 3.3) / 65535.0
        dien_ap = (tong_ap / float(so_mau)) * self.ti_le
        if dien_ap < self.ap_min:
            return None, None
        dien_ap = round(dien_ap, 2)
        return ap_ra_mucpin(dien_ap), dien_ap
