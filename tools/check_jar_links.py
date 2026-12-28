#!/usr/bin/env python3
"""Every call and field use from our code into our code must still find its target in the renamed jar.

The renamer can give one of our own methods a Minecraft SRG name (a static `is(Entity)` became `m_7306_`, because a
mixin made its interface part of Entity) and leave some callers on the old name: the game then dies with
NoSuchMethodError. Development runs and GameTests do not rename, so only the jar shows it.

Usage: check_jar_links.py <renamed jar> <unrenamed jar>
"""
import struct
import sys
import zipfile

OURS = 'io/github/neworangecatfish/'


def parse(data):
    """(name, parents, declared members, used members) of one class file."""
    count = struct.unpack_from('>H', data, 8)[0]
    pool, at, i = {}, 10, 1
    while i < count:
        tag = data[at]
        at += 1
        if tag == 1:
            n = struct.unpack_from('>H', data, at)[0]
            pool[i] = data[at + 2:at + 2 + n].decode('utf-8', 'replace')
            at += 2 + n
        elif tag in (7, 8, 16, 19, 20):
            pool[i] = (tag, struct.unpack_from('>H', data, at)[0])
            at += 2
        elif tag == 15:
            at += 3
        else:
            size = 8 if tag in (5, 6) else 4
            if size == 4:
                pool[i] = (tag, *struct.unpack_from('>HH', data, at))
            at += size
            if tag in (5, 6):
                i += 1
        i += 1

    def class_name(index):
        return pool[pool[index][1]] if index else None

    _, this, sup, n_interfaces = struct.unpack_from('>HHHH', data, at)
    at += 8
    parents = [class_name(sup)] + [class_name(x) for x in struct.unpack_from('>%dH' % n_interfaces, data, at)]
    at += 2 * n_interfaces
    declared = set()
    for _ in ('fields', 'methods'):
        n = struct.unpack_from('>H', data, at)[0]
        at += 2
        for _ in range(n):
            _, name, desc, attributes = struct.unpack_from('>HHHH', data, at)
            at += 8
            declared.add((pool[name], pool[desc]))
            for _ in range(attributes):
                at += 6 + struct.unpack_from('>I', data, at + 2)[0]
    used = set()
    # 9 = field, 10 = method, 11 = interface method; method references (::) point at these entries too
    for entry in pool.values():
        if isinstance(entry, tuple) and entry[0] in (9, 10, 11):
            _, name, desc = pool[entry[2]]
            used.add((class_name(entry[1]), pool[name], pool[desc]))
    return class_name(this), [p for p in parents if p], declared, used


def load(path):
    with zipfile.ZipFile(path) as jar:
        parsed = [parse(jar.read(n)) for n in jar.namelist() if n.startswith(OURS) and n.endswith('.class')]
    return {name: (parents, declared, used) for name, parents, declared, used in parsed}


def declares(classes, owner, member):
    """Whether one of our classes in the owner's line declares the member."""
    todo = [owner]
    while todo:
        known = classes.get(todo.pop())
        if known:
            if member in known[1]:
                return True
            todo.extend(known[0])
    return False


def main():
    renamed, plain = load(sys.argv[1]), load(sys.argv[2])
    if not renamed or not plain:
        sys.exit('check_jar_links: no classes of ours found')
    broken, checked = [], 0
    for source, (_, _, used) in sorted(renamed.items()):
        for owner, name, desc in sorted(used):
            if owner not in renamed:
                continue
            checked += 1
            # still under its old name at the call, ours before renaming, and no longer declared under that name
            if declares(plain, owner, (name, desc)) and not declares(renamed, owner, (name, desc)):
                broken.append('%s uses %s.%s%s, which the renamed jar does not have' % (source, owner, name, desc))
    for line in broken:
        print('BROKEN ' + line)
    print('check_jar_links: %d classes, %d uses, %d broken (ran)' % (len(renamed), checked, len(broken)))
    sys.exit(1 if broken else 0)


if __name__ == '__main__':
    main()
