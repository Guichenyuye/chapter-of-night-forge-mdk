#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
fix_obj_names.py —— OBJ 对象名去重工具（夜之章项目专用）

【为什么需要这个脚本】
Forge 的 OBJ 加载器（forge:obj）是这样组织网格的：
它把 OBJ 里每一个 `o 名字` 当成一个独立对象来读，然后塞进一个
"名字 -> 对象" 的 Map 里。

问题就出在这个 Map：**同名的对象会互相覆盖**。
Blockbench 导出 OBJ 时，所有立方体默认都叫 `o cube`（54 个方块 = 54 个同名对象），
于是 54 个里只有最后一个活下来，游戏里就只剩"一小块"。
（这就是之前镰刀只显示一小块的真正原因。）

【这个脚本做什么】
扫描 OBJ 里所有 `o xxx` 行，把「出现超过一次」的名字按出现顺序改成：
    cube   ->  cube_1 / cube_2 / cube_3 ...
只出现一次的名字保持原样，不动。
已经是唯一名字的文件再跑一次不会有任何变化（幂等，随便重复跑）。

【怎么用】
    # 处理项目里默认的镰刀模型
    python tools/fix_obj_names.py

    # 处理指定文件（可以一次给多个）
    python tools/fix_obj_names.py 模型A.obj 模型B.obj

    # 只看会改什么，不写文件
    python tools/fix_obj_names.py --dry-run

以后 Blockbench 重新导出覆盖了 shadow_scythe.obj，跑一遍这个脚本就行，
不用再手工数方块、手工改名。
"""

import argparse
import os
import sys
from collections import Counter, defaultdict

# 项目里默认要处理的 OBJ（相对于仓库根目录）
DEFAULT_OBJ = os.path.join(
    "src", "main", "resources", "assets", "chapter_of_night",
    "models", "item", "shadow_scythe.obj",
)


def collect_object_names(lines):
    """返回 [(行号, 名字), ...]，只认 `o ` 开头的行。"""
    result = []
    for index, line in enumerate(lines):
        if line.startswith("o "):
            name = line[2:].strip()
            if name:
                result.append((index, name))
    return result


def fix_file(path, dry_run=False):
    with open(path, "r", encoding="utf-8", errors="replace") as handle:
        # 用 splitlines 保留原有换行风格，后面用 os.linesep 统一写回
        lines = handle.read().splitlines()

    objects = collect_object_names(lines)
    if not objects:
        print("  [跳过] 没有找到 `o ` 对象行：%s" % path)
        return 0

    counter = Counter(name for _, name in objects)
    duplicated = {name for name, count in counter.items() if count > 1}
    if not duplicated:
        print("  [无需修改] %d 个对象名已经全部唯一：%s" % (len(objects), path))
        return 0

    # 已经被别的对象占用的名字，避免新生成的名字再撞车
    used = set(counter.keys())
    sequence = defaultdict(int)
    changes = []

    for index, name in objects:
        if name not in duplicated:
            continue
        sequence[name] += 1
        new_name = "%s_%d" % (name, sequence[name])
        # 极端情况：原文件里本来就有 cube_1，那就继续往后挪
        while new_name in used:
            sequence[name] += 1
            new_name = "%s_%d" % (name, sequence[name])
        used.add(new_name)
        lines[index] = "o " + new_name
        changes.append((index + 1, name, new_name))

    print("  重复名字 %d 组，需要改名 %d 处：%s"
          % (len(duplicated), len(changes), path))
    for line_no, old, new in changes[:10]:
        print("    第 %d 行: %s -> %s" % (line_no, old, new))
    if len(changes) > 10:
        print("    ... 其余 %d 处省略" % (len(changes) - 10))

    if dry_run:
        print("  [dry-run] 没有写入文件")
        return len(changes)

    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        handle.write("\n".join(lines) + "\n")
    print("  已写回：%s" % path)
    return len(changes)


def main():
    parser = argparse.ArgumentParser(description="把 OBJ 里重复的 o 对象名改成 名字_1、名字_2 ...")
    parser.add_argument("files", nargs="*", help="要处理的 OBJ 文件，默认处理项目里的 shadow_scythe.obj")
    parser.add_argument("--dry-run", action="store_true", help="只看会改什么，不写文件")
    args = parser.parse_args()

    root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    targets = args.files or [os.path.join(root, DEFAULT_OBJ)]

    total = 0
    for target in targets:
        if not os.path.isfile(target):
            print("  [错误] 文件不存在：%s" % target)
            continue
        total += fix_file(target, dry_run=args.dry_run)

    print("\n完成，共改动 %d 处。" % total)
    return 0


if __name__ == "__main__":
    sys.exit(main())
