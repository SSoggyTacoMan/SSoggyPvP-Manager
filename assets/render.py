#!/usr/bin/env python3
"""Draws the icon and banner from the pixel maps below. Usage: python3 assets/render.py"""
import pathlib
import struct
import zlib

HERE = pathlib.Path(__file__).parent

COLORS = {
    "background": "#143b40", "floor": "#0e2c30", "floor_light": "#1b4a4f",
    "blade": "#eef3ea", "blade_shade": "#a9c6c1", "blade_edge": "#7fa5a3",
    "on": "#ee5137", "on_shade": "#b93524", "off": "#5d7f80", "off_shade": "#446466",
    "knob": "#fff6df", "knob_shade": "#dccba4",
    "gold": "#e8ac3c", "gold_shade": "#b57d24",
    "leather": "#a0623a", "leather_shade": "#744326",
    "water": "#62cbea", "water_light": "#c9f1fa",
    "skin": "#d9a47c", "hair": "#4b3226", "legs": "#2f4a6d", "boots": "#22344d",
    "red_shirt": "#c9563c", "blue_shirt": "#4d9ab5", "green_shirt": "#6da35a", "eye": "#22343a",
}


class Canvas:
    def __init__(self, width, height):
        self.width, self.height = width, height
        self.rows = [[COLORS["background"]] * width for _ in range(height)]

    def rect(self, x, y, width, height, color):
        for row in range(max(0, y), min(self.height, y + height)):
            for column in range(max(0, x), min(self.width, x + width)):
                self.rows[row][column] = COLORS[color]

    def bitmap(self, x, y, lines, colors, scale=1):
        """Draws text rows; every character found in `colors` becomes a pixel."""
        for row, line in enumerate(lines):
            for column, char in enumerate(line):
                if char in colors:
                    self.rect(x + column * scale, y + row * scale, scale, scale, colors[char])

    def save(self, name, scale):
        svg = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {self.width} {self.height}" '
               f'width="{self.width * scale}" height="{self.height * scale}" shape-rendering="crispEdges">']
        for y, row in enumerate(self.rows):
            start = 0
            for x in range(1, self.width + 1):
                if x == self.width or row[x] != row[start]:
                    svg.append(f'<path fill="{row[start]}" d="M{start} {y}h{x - start}v1H{start}z"/>')
                    start = x
        (HERE / f"{name}.svg").write_text("\n".join(svg + ["</svg>", ""]))

        raw = bytearray()
        for row in self.rows:
            line = b"".join(bytes.fromhex(color[1:]) * scale for color in row)
            raw += (b"\0" + line) * scale

        def chunk(kind, data):
            return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))

        header = struct.pack(">IIBBBBB", self.width * scale, self.height * scale, 8, 2, 0, 0, 0)
        (HERE / f"{name}.png").write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header)
                                           + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b""))


SWORD = [
    "...........gggggG...........",
    "...........gggGGG...........",
    "............hhHH............",
    "............HHHH............",
    "............hhHH............",
    "............HHHH............",
    "....rrrrrrrrrrrrrrrrrrrr....",
    "...rrrrrrrrrrrrrrrkkkkrrr...",
    "..rrrrrrrrrrrrrrrkkkkkkrrr..",
    "..rrrrrrrrrrrrrrrkkkkkkrrr..",
    "..RrrrrrrrrrrrrrrkkkkkKrrR..",
    "...RrrrrrrrrrrrrrrKKKKrrR...",
    "....RRRRRRRRRRRRRRRRRRRR....",
    "..........bbbbessss.........",
    "..........bbbbessss.........",
    "..........bbbbessss...w.....",
    "..........bbbbessss...w.....",
    "..........bbbbessss..www....",
    "..........bbbbessss..lww....",
    "..........bbbbessss.wlwww...",
    "..........bbbbessss.wwwww...",
    "..........bbbbessss..www....",
    "..........bbbbessss.........",
    "..........bbbbessss.........",
    "..........bbbbessss.........",
    "...........bbbesss..........",
    "............bbess...........",
    ".............bes............",
    "..............e.............",
]
SWORD_COLORS = {"g": "gold", "G": "gold_shade", "r": "on", "R": "on_shade", "k": "knob", "K": "knob_shade",
                "h": "leather", "H": "leather_shade",
                "b": "blade", "s": "blade_shade", "e": "blade_edge", "w": "water", "l": "water_light"}

LETTERS = {
    "S": [".#####.", "##...##", "##.....", "##.....", ".#####.", ".....##", ".....##", "##...##", ".#####."],
    "P": ["######.", "##...##", "##...##", "##...##", "######.", "##.....", "##.....", "##.....", "##....."],
    "o": ["", "", "", ".####.", "##..##", "##..##", "##..##", "##..##", ".####."],
    "g": ["", "", "", ".#####", "##..##", "##..##", "##..##", "##..##", ".#####", "....##", "....##", ".####."],
    "y": ["", "", "", "##..##", "##..##", "##..##", "##..##", "##..##", ".#####", "....##", "....##", ".####."],
    "v": ["", "", "", "##..##", "##..##", "##..##", "##..##", ".####.", "..##.."],
}
CAPITALS = {
    "A": [".##.", "#..#", "#..#", "####", "#..#", "#..#"], "B": ["###.", "#..#", "###.", "#..#", "#..#", "###."],
    "D": ["###.", "#..#", "#..#", "#..#", "#..#", "###."], "E": ["####", "#...", "###.", "#...", "#...", "####"],
    "G": [".###", "#...", "#.##", "#..#", "#..#", ".###"], "I": ["###", ".#.", ".#.", ".#.", ".#.", "###"],
    "L": ["#...", "#...", "#...", "#...", "#...", "####"], "M": ["#...#", "##.##", "#.#.#", "#...#", "#...#", "#...#"],
    "N": ["#..#", "##.#", "####", "#.##", "#..#", "#..#"], "O": [".##.", "#..#", "#..#", "#..#", "#..#", ".##."],
    "P": ["###.", "#..#", "#..#", "###.", "#...", "#..."], "S": [".###", "#...", ".##.", "...#", "...#", "###."],
    "T": ["#####", "..#..", "..#..", "..#..", "..#..", "..#.."], "Y": ["#.#", "#.#", "#.#", ".#.", ".#.", ".#."],
    "Z": ["####", "...#", "..#.", ".#..", "#...", "####"],
}


def icon():
    canvas = Canvas(32, 32)
    canvas.bitmap(2, 1, SWORD, SWORD_COLORS)
    return canvas


def wordmark(canvas, x, y):
    for index, letter in enumerate("SSoggyPvP"):
        color = "blade" if index < 6 else "on"
        canvas.bitmap(x, y, LETTERS[letter], {"#": color}, scale=2)
        x += (len(LETTERS[letter][-1]) + 1) * 2
    return x


def label(canvas, x, y, text, color):
    for char in text:
        if char == " ":
            x += 3
            continue
        canvas.bitmap(x, y, CAPITALS[char], {"#": color})
        x += len(CAPITALS[char][0]) + 1
    return x


def switch(canvas, x, y, on):
    track, shade = ("on", "on_shade") if on else ("off", "off_shade")
    canvas.rect(x + 1, y, 10, 6, track)
    canvas.rect(x, y + 1, 12, 4, track)
    canvas.rect(x + 1, y + 5, 10, 1, shade)
    canvas.rect(x + (7 if on else 1), y + 1, 4, 4, "knob")


def fighter(canvas, x, ground, shirt, facing, armed):
    """A 6x18 figure standing on `ground`, looking left (-1) or right (1)."""
    canvas.rect(x, ground - 18, 6, 6, "skin")
    canvas.rect(x, ground - 18, 6, 2, "hair")
    canvas.rect(x if facing > 0 else x + 5, ground - 16, 1, 2, "hair")
    canvas.rect(x + (4 if facing > 0 else 1), ground - 15, 1, 1, "eye")
    canvas.rect(x, ground - 12, 6, 6, shirt)
    canvas.rect(x, ground - 6, 6, 5, "legs")
    canvas.rect(x + 3, ground - 6, 1, 6, "background")
    canvas.rect(x, ground - 1, 3, 1, "boots")
    canvas.rect(x + 4, ground - 1, 2, 1, "boots")
    if not armed:
        return
    hand = x + 6 if facing > 0 else x - 1
    canvas.rect(hand if facing > 0 else hand - 1, ground - 11, 2, 2, "skin")
    canvas.rect(hand + facing, ground - 12, 1, 1, "gold_shade")
    for step in range(3):
        canvas.rect(hand + facing * (2 + step), ground - 13 - step, 1, 1, "gold" if step == 0 else "blade")
        canvas.rect(hand + facing * (2 + step), ground - 14 - step, 1, 1, "gold" if step == 0 else "blade_shade")


def banner():
    canvas = Canvas(320, 96)
    ground = 78
    canvas.rect(0, ground, 320, 18, "floor")
    canvas.rect(0, ground, 320, 1, "floor_light")
    canvas.bitmap(12, 13, SWORD, SWORD_COLORS, scale=2)

    wordmark(canvas, 74, 22)
    x = 75
    for text in ("TOGGLE", "ZONES", "PLAYTIME DEBT"):
        x = label(canvas, x, 54, text, "blade_shade") + 3
        if text != "PLAYTIME DEBT":
            canvas.rect(x, 56, 2, 2, "on")
            x += 5

    # a forced zone: two players fight inside it, a third one minds their own business outside
    left, right, top = 250, 308, 40
    canvas.rect(left, ground, right - left, 3, "on_shade")
    canvas.rect(left, ground, right - left, 1, "on")
    for y in range(top, ground, 4):
        canvas.rect(left, y, 1, 2, "on")
        canvas.rect(right - 1, y, 1, 2, "on")
    for x in range(left, right, 4):
        canvas.rect(x, top, 2, 1, "on")
    fighter(canvas, 260, ground, "red_shirt", 1, True)
    fighter(canvas, 292, ground, "blue_shirt", -1, True)
    switch(canvas, 257, ground - 28, True)
    switch(canvas, 289, ground - 28, True)
    fighter(canvas, 228, ground, "green_shirt", -1, False)
    switch(canvas, 225, ground - 28, False)
    return canvas


if __name__ == "__main__":
    icon().save("icon", 16)
    banner().save("banner", 5)
