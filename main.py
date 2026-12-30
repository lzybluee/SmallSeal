import random
import sys

import matplotlib
matplotlib.use("TkAgg")

import matplotlib.pyplot as plt
import pyperclip
from PIL import Image, ImageDraw, ImageFont

WINDOW_SIZE = 500
SEAL_FONT_SIZE = 460
NORMAL_FONT_SIZE = 400
OFFSET_Y = -40


class FontShow:
    def __init__(self):
        self.index = 0
        self.face = 0

        with open(sys.argv[1] if len(sys.argv) > 1 else 'seal.txt', 'r', encoding='utf8') as file:
            self.chars = file.read().splitlines()

        self.entries = {}
        for entry in self.chars:
            for c in entry:
                self.entries.setdefault(c, []).append(entry)
        random.shuffle(self.chars)

        self.normal_font = ImageFont.truetype('FZXKTK.TTF', NORMAL_FONT_SIZE)

        if len(sys.argv) > 1 and 'oracle' in sys.argv[1]:
            self.seal_font = ImageFont.truetype('FZJIAGW.TTF', SEAL_FONT_SIZE)
        else:
            self.seal_font = ImageFont.truetype('FZXZTK.TTF', SEAL_FONT_SIZE)

        self.fig, ax = plt.subplots(figsize=(WINDOW_SIZE, WINDOW_SIZE), dpi=1)
        self.im = ax.imshow(self.get_img())

        self.fig.canvas.manager.set_window_title('Seal')
        self.fig.canvas.manager.toolbar.pack_forget()
        window = self.fig.canvas.manager.window
        size = round(WINDOW_SIZE * window.winfo_fpixels('1i') / 96)
        x = (window.winfo_screenwidth() - size) // 2
        y = (window.winfo_screenheight() - size) // 2
        window.geometry(f'+{x}+{y}')
        self.fig.canvas.mpl_connect('key_press_event', self.on_key)
        self.fig.canvas.mpl_connect('button_press_event', self.on_mouse)
        self.fig.canvas.mpl_connect('scroll_event', self.on_scroll)

        ax.axis('off')

        plt.show()

    def get_char(self):
        return self.chars[self.index][self.face - 1 if self.face else 0]

    def get_img(self):
        img_size = (WINDOW_SIZE, WINDOW_SIZE)
        image = Image.new('RGB', img_size, color='white')
        draw = ImageDraw.Draw(image)

        char = self.get_char()
        font = self.normal_font if self.face else self.seal_font
        bbox = draw.textbbox((0, 0), char, font=font)

        text_width = bbox[2] - bbox[0]
        text_height = bbox[3] - bbox[1]

        position = ((img_size[0] - text_width) // 2, (img_size[1] - text_height) // 2 + OFFSET_Y)
        draw.text(position, char, font=font, fill='black')
        return image

    def switch(self, step):
        self.face = (self.face + step) % (len(self.chars[self.index]) + 1)

    def slide(self, left):
        if left:
            self.index -= 1
            if self.index == -1:
                self.index = len(self.chars) - 1
            self.face = 0
        else:
            self.index += 1
            if self.index == len(self.chars):
                self.index = 0
            self.face = 0

    def get_clip(self):
        if text := pyperclip.paste():
            i = 1
            for c in text:
                if ord(c) > 127:
                    for entry in self.entries.get(c, [c]):
                        self.chars.insert(self.index + i, entry)
                        i += 1
            if i > 1:
                self.index += 1
                self.face = 0

    def on_key(self, event):
        if event.key == 'left':
            self.slide(True)
        elif event.key == 'right':
            self.slide(False)
        elif event.key == 'up':
            self.switch(-1)
        elif event.key == 'down':
            self.switch(1)
        elif event.key == 'c' or event.key == 'ctrl+c':
            pyperclip.copy(self.get_char())
        elif event.key == 'v' or event.key == 'ctrl+v':
            self.get_clip()
        else:
            return

        self.show()

    def on_mouse(self, event):
        if event.button == 1:
            self.switch(1)
        elif event.button == 2:
            pyperclip.copy(self.get_char())
        elif event.button == 3:
            self.switch(-1)

        self.show()

    def on_scroll(self, event):
        if event.step > 0:
            self.slide(True)
        else:
            self.slide(False)

        self.show()

    def show(self):
        self.im.set_data(self.get_img())
        self.fig.canvas.draw_idle()


if __name__ == '__main__':
    FontShow()
