from machine import PWM, Pin


# main
class dc:
    def __init__(self, rpwm=12, lpwm=13, tan_so=10_000, toc_do=25, thuan_rpwm=True):
        self.toc_do = int(toc_do)
        self.thuan_rpwm = bool(thuan_rpwm)
        self.dang_quay = False
        self.rpwm = PWM(Pin(int(rpwm)), freq=int(tan_so))
        self.lpwm = PWM(Pin(int(lpwm)), freq=int(tan_so))
        self.dung()

    def quay_thuan(self, toc_do=None):
        pt = max(0.0, min(100.0, float(self.toc_do if toc_do is None else toc_do)))
        xung = int((pt / 100.0) * 65535)
        if not xung:
            self.dung()
            return
        chay, tat = (self.rpwm, self.lpwm) if self.thuan_rpwm else (self.lpwm, self.rpwm)
        tat.duty_u16(0)
        chay.duty_u16(xung)
        self.dang_quay = True

    def dung(self):
        self.rpwm.duty_u16(0)
        self.lpwm.duty_u16(0)
        self.dang_quay = False
