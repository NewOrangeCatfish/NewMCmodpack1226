#!/usr/bin/env python3
"""E3/E4: extract block and item numbers from decompiled BTW CE 3.1.1 into data/blocks.json and data/items.json.

Static reading only. Nothing here runs Minecraft or BTW. Run through tools/extract_blocks_items.sh, which
sets up a venv with tree-sitter and decompiles the api/ package into work/src-api if needed.

How it works (our own method, no BTW code is copied into the output):
  1. Parse every decompiled class in work/src (btw.*) and work/src-api (api.*) with tree-sitter-java.
  2. Partially evaluate each registry assignment in BTWBlocks.instantiateModBlocks and
     BTWItems.instantiateModItems: constructor arguments are bound to parameters, super(...) chains are
     followed, `this.setX(...)` calls and `this.field = ...` assignments are recorded in order, helper
     methods of BTW classes are followed one level deep, then the trailing `.setY(...)` chain is applied.
  3. Calls are translated to named properties through the tables below. Vanilla methods still carry
     intermediary names (method_442 ...). The tables are (inferred) from usage, see MAPPING_NOTES.
  4. Constant overrides (a method whose body is `return <constant>;`) and drop calls are collected per class.
Only facts (numbers, names, flags) and the BTW class name as "source" are written.
"""
import argparse
import json
import os
import re
import sys
from pathlib import Path

import tree_sitter_java
from tree_sitter import Language, Parser

ROOT = Path(__file__).resolve().parent.parent
WORK = ROOT / "work"
LANG = Language(tree_sitter_java.language())
PARSER = Parser(LANG)


# ------------------------------------------------------------------ values
class Unk:
    def __init__(self, why=""):
        self.why = why

    def __repr__(self):
        return "Unk(%s)" % self.why


def is_unk(v):
    return isinstance(v, Unk)


def jsonable(v):
    if isinstance(v, Unk):
        return {"unresolved": v.why}
    if isinstance(v, dict):
        return {k: jsonable(x) for k, x in v.items()}
    if isinstance(v, (list, tuple)):
        return [jsonable(x) for x in v]
    return v


def num(v):
    return isinstance(v, (int, float)) and not isinstance(v, bool)


# ------------------------------------------------------------------ vanilla enums that BTW changes (read from the patch)
JAVAP = os.environ.get("JAVAP", "/usr/lib/jvm/java-17-openjdk-amd64/bin/javap")
# class -> (constructor parameter names after (String name, int ordinal), accessor method -> field name). (read) from the patched bytecode.
PATCH_ENUMS = {
    "class_1070": {  # tool material
        "params": ["harvest_level", "max_uses", "efficiency", "damage_bonus", "enchantability",
                   "infernal_max_enchantment_cost", "infernal_max_num_enchants"],
        "accessors": {"method_3402": "harvest_level", "method_3399": "max_uses", "method_3400": "efficiency",
                      "method_3401": "damage_bonus", "method_3403": "enchantability",
                      "getInfernalMaxEnchantmentCost": "infernal_max_enchantment_cost",
                      "getInfernalMaxNumEnchants": "infernal_max_num_enchants"},
    },
    "class_1029": {  # armor material
        "params": ["durability_factor", "damage_reduction_by_slot", "enchantability"],
        "accessors": {},
    },
}


def javap_patch_method(data, cname, method):
    import subprocess, tempfile
    hexcode = None
    for e in data["differenceList"]:
        if e.get("className") == "net/minecraft/" + cname and e.get("methodName") == method and "content" in e:
            hexcode = e["content"]
    if hexcode is None:
        return None
    with tempfile.TemporaryDirectory(dir=str(WORK)) as td:
        fp = Path(td) / "c.class"
        fp.write_bytes(bytes.fromhex(hexcode))
        return subprocess.run([JAVAP, "-c", "-p", str(fp)], capture_output=True, text=True).stdout


def read_armor_base_array(data):
    """First int[4] stored by class_1028.<clinit> (per-slot durability base, read from the patch)."""
    txt = javap_patch_method(data, "class_1028", "<clinit>")
    if not txt:
        return None
    arr, vals = None, []
    for line in txt.splitlines():
        m = re.match(r"\s*\d+:\s+(\w+)\s*(.*)", line)
        if not m:
            continue
        op, rest = m.group(1), m.group(2)
        if op == "newarray" and arr is None:
            arr = []
        elif arr is not None and op in ("bipush", "sipush"):
            arr.append(int(rest.split()[0]))
        elif arr is not None and op == "putstatic":
            break
    return [x for x in (arr or [])][:4] if arr else None


def read_patch_enums(patch_path):
    """Return {class: {const_name: {"field": ..., "ordinal": n, **params}}} from the <clinit> bytecode stored in the ASM-delta patch."""
    import gzip, subprocess, tempfile
    out = {}
    try:
        data = json.load(gzip.open(patch_path))
    except Exception as e:  # patch missing: enum values stay unresolved
        return out, "patch unreadable: %s" % e
    out["armor_base_durability"] = read_armor_base_array(data)
    for cname, spec in PATCH_ENUMS.items():
        key = "net/minecraft/" + cname
        hexcode = None
        for e in data["differenceList"]:
            if e.get("className") == key and e.get("methodName") == "<clinit>" and "content" in e:
                hexcode = e["content"]
        if hexcode is None:
            continue
        with tempfile.TemporaryDirectory(dir=str(WORK)) as td:
            fp = Path(td) / "c.class"
            fp.write_bytes(bytes.fromhex(hexcode))
            txt = subprocess.run([JAVAP, "-c", "-p", str(fp)], capture_output=True, text=True).stdout
        consts = {}
        stack = []
        for line in txt.splitlines():
            m = re.match(r"\s*\d+:\s+(\w+)\s*(.*)", line)
            if not m:
                continue
            op, rest = m.group(1), m.group(2)
            if op == "new":
                stack.append("NEW")
            elif op == "dup":
                stack.append(stack[-1])
            elif op.startswith("iconst_"):
                stack.append(-1 if op.endswith("m1") else int(op[-1]))
            elif op.startswith("fconst_"):
                stack.append(float(op[-1]))
            elif op in ("bipush", "sipush"):
                stack.append(int(rest.split()[0]))
            elif op in ("ldc", "ldc_w"):
                mm = re.search(r"//\s+(float|int|String)\s+(.*)", rest)
                if mm:
                    kind, val = mm.group(1), mm.group(2).strip()
                    stack.append(float(val.rstrip("f")) if kind == "float" else int(val) if kind == "int" else val)
            elif op == "newarray":
                n = stack.pop()
                stack.append([0] * n)
            elif op == "iastore":
                v = stack.pop()
                i = stack.pop()
                arr = stack.pop()
                arr[i] = v
            elif op == "invokespecial":
                mm = re.search(r'"<init>":\((.*?)\)V', rest)
                desc = mm.group(1)
                n = len(re.findall(r"\[?I|\[?F|\[?L[^;]+;|\[?D|\[?Z|\[?J", desc))
                args = [stack.pop() for _ in range(n)][::-1]
                stack.pop()  # dup of new
                stack.pop()  # new
                stack.append(("OBJ", args))
            elif op == "putstatic":
                if stack and isinstance(stack[-1], tuple) and stack[-1][0] == "OBJ":
                    args = stack.pop()[1]
                    fld = re.search(r"Field\s+net/minecraft/%s\.(\w+):" % cname, rest).group(1)
                    name, ordinal, vals = args[0], args[1], args[2:]
                    ent = {"field": fld, "ordinal": ordinal}
                    for pn, pv in zip(spec["params"], vals):
                        ent[pn] = pv
                    consts[name] = ent
        out[cname] = consts
    return out, None


# ------------------------------------------------------------------ source index
class ClassInfo:
    def __init__(self, name, path, node, src, pkg):
        self.name, self.path, self.node, self.src, self.pkg = name, path, node, src, pkg
        self.parent = None
        self.is_enum = node.type == "enum_declaration"
        self.ctors = []
        self.methods = []
        self.consts = {}        # static final constants: name -> expr node
        self.enum_consts = {}   # name -> args node (list of arg nodes)
        self.static_assigns = {}  # name -> expr node (static init blocks)
        self.static_fields = set()  # all static field names (final or not)
        self.interfaces = []
        body = node.child_by_field_name("body")
        sup = node.child_by_field_name("superclass")
        if sup is not None:
            self.parent = text(sup, src).replace("extends", "").strip().split("<")[0].strip()
        if body is None:
            return
        for ch in body.named_children:
            self._member(ch)

    def _member(self, ch):
        src = self.src
        t = ch.type
        if t == "constructor_declaration":
            self.ctors.append(ch)
        elif t == "method_declaration":
            self.methods.append(ch)
        elif t == "field_declaration":
            mods = text(ch.children[0], src) if ch.children and ch.children[0].type == "modifiers" else ""
            if "static" in mods:
                for d in ch.named_children:
                    if d.type == "variable_declarator":
                        self.static_fields.add(text(d.child_by_field_name("name"), src))
            if "static" in mods and "final" in mods:
                for d in ch.named_children:
                    if d.type == "variable_declarator":
                        v = d.child_by_field_name("value")
                        if v is not None:
                            self.consts[text(d.child_by_field_name("name"), src)] = v
        elif t == "enum_constant":
            nm = text(ch.child_by_field_name("name"), src)
            a = ch.child_by_field_name("arguments")
            self.enum_consts[nm] = [x for x in a.named_children] if a is not None else []
        elif t == "enum_body_declarations":
            for c2 in ch.named_children:
                self._member(c2)
        elif t == "static_initializer":
            for st in walk(ch):
                if st.type == "assignment_expression":
                    l = st.child_by_field_name("left")
                    if l is not None and l.type == "identifier":
                        self.static_assigns[text(l, src)] = st.child_by_field_name("right")


def text(node, src):
    return src[node.start_byte:node.end_byte].decode("utf8", "replace")


def walk(node):
    yield node
    for c in node.children:
        yield from walk(c)


class Index:
    def __init__(self, roots):
        self.classes = {}
        self.dups = []
        for root, prefix in roots:
            for p in sorted(Path(root).rglob("*.java")):
                src = p.read_bytes()
                tree = PARSER.parse(src)
                pkg = ""
                for ch in tree.root_node.named_children:
                    if ch.type == "package_declaration":
                        pkg = text(ch, src).replace("package", "").replace(";", "").strip()
                for ch in tree.root_node.named_children:
                    if ch.type in ("class_declaration", "enum_declaration", "interface_declaration"):
                        name = text(ch.child_by_field_name("name"), src)
                        ci = ClassInfo(name, p, ch, src, pkg)
                        if name in self.classes:
                            self.dups.append(name)
                        self.classes[name] = ci

    def get(self, name):
        return self.classes.get(name)

    def chain(self, name):
        out = []
        seen = set()
        while name and name in self.classes and name not in seen:
            seen.add(name)
            out.append(self.classes[name])
            name = self.classes[name].parent
        return out, name  # name = first unresolved parent (or None)


# ------------------------------------------------------------------ evaluator
ITEM_ID_FIELDS = ("field_4308",)     # Item.itemID (inferred)
BLOCK_ID_FIELDS = ("field_466",)     # Block.blockID (inferred)


class Inst:
    """The recorded state of one constructed object."""

    def __init__(self, cls):
        self.cls = cls
        self.calls = []            # dicts: m, args, via, cond
        self.assigns = {}          # this.field = value
        self.chain = []            # class names visited (derived first)
        self.unresolved_supers = []  # (class, args)
        self.static_writes = []    # (target, value)
        self.notes = []


BLOCK_FIELD_ATTRS = {"field_467": "hardness", "field_468": "stored_resistance", "field_479": "step_sound", "field_481": "material"}


class Evaluator:
    patch_enums = {}
    block_props = {}   # BTW block name -> {"hardness", "stored_resistance", "step_sound", "material"} filled while extracting

    def __init__(self, idx):
        self.idx = idx
        self.enum_cache = {}

    def patch_enum_obj(self, cname, member):
        """class_1070.field_4365 or class_1070.SOULFORGED_STEEL -> object with the patched numbers."""
        consts = self.patch_enums.get(cname)
        if not consts:
            return None
        for nm, ent in consts.items():
            if member == nm or member == ent["field"]:
                return {"patch_enum": cname, "name": nm, "fields": {k: v for k, v in ent.items() if k not in ("field", "ordinal")}}
        return None

    # --- generic expression evaluation
    def ev(self, node, env, cls=None):
        if node is None:
            return Unk("none")
        src = self.cur_src(cls)
        t = node.type
        if t in ("decimal_integer_literal", "hex_integer_literal", "octal_integer_literal", "binary_integer_literal"):
            s = text(node, src).replace("_", "").rstrip("lL")
            try:
                return int(s, 0) if not s.startswith("0") or s in ("0",) or s.lower().startswith(("0x", "0b")) else int(s, 8)
            except ValueError:
                return Unk("int")
        if t in ("decimal_floating_point_literal", "hex_floating_point_literal"):
            s = text(node, src).rstrip("fFdD")
            try:
                return float(s)
            except ValueError:
                return Unk("float")
        if t == "string_literal":
            s = text(node, src)
            return s[1:-1]
        if t == "character_literal":
            return text(node, src)[1:-1]
        if t == "true":
            return True
        if t == "false":
            return False
        if t == "null_literal":
            return None
        if t == "parenthesized_expression":
            return self.ev(node.named_children[0], env, cls)
        if t == "cast_expression":
            v = self.ev(node.child_by_field_name("value"), env, cls)
            ty = text(node.child_by_field_name("type"), src)
            if ty in ("int", "long", "short", "byte") and num(v):
                return int(v)
            if ty in ("float", "double") and num(v):
                return float(v)
            return v
        if t == "unary_expression":
            op = text(node.children[0], src)
            v = self.ev(node.child_by_field_name("operand"), env, cls)
            if op == "-" and num(v):
                return -v
            if op == "+" and num(v):
                return v
            if op == "!" and isinstance(v, bool):
                return not v
            return Unk("unary")
        if t == "binary_expression":
            a = self.ev(node.child_by_field_name("left"), env, cls)
            b = self.ev(node.child_by_field_name("right"), env, cls)
            op = text(node.child_by_field_name("operator"), src)
            if num(a) and num(b):
                try:
                    if op == "+":
                        return a + b
                    if op == "-":
                        return a - b
                    if op == "*":
                        return a * b
                    if op == "/":
                        if isinstance(a, int) and isinstance(b, int):
                            return int(a / b)
                        return a / b
                    if op == "%":
                        return a % b
                    if op == ">>" and isinstance(a, int) and isinstance(b, int):
                        return a >> b
                    if op == "<<" and isinstance(a, int) and isinstance(b, int):
                        return a << b
                    if op == "&" and isinstance(a, int) and isinstance(b, int):
                        return a & b
                except ZeroDivisionError:
                    return Unk("div0")
            if op == "+" and isinstance(a, str) and isinstance(b, str):
                return a + b
            if op == "/" and isinstance(a, dict) and "derived_from" in a and num(b):
                return {**a, "divided_by": b}
            if op in ("==", "!=", "<", ">", "<=", ">=") and num(a) and num(b):
                return {"==": a == b, "!=": a != b, "<": a < b, ">": a > b, "<=": a <= b, ">=": a >= b}[op]
            if op in ("==", "!=") and isinstance(a, dict) and isinstance(b, dict):
                ka = a.get("name") or a.get("ref") or a.get("enum")
                kb = b.get("name") or b.get("ref") or b.get("enum")
                if ka is not None and kb is not None and (("patch_enum" in a) == ("patch_enum" in b)):
                    return (ka == kb) if op == "==" else (ka != kb)
            if op in ("==", "!=") and isinstance(a, bool) and isinstance(b, bool):
                return (a == b) if op == "==" else (a != b)
            if op == "&&":
                if a is False or b is False:
                    return False
                if a is True and b is True:
                    return True
            if op == "||":
                if a is True or b is True:
                    return True
                if a is False and b is False:
                    return False
            return Unk("binary")
        if t == "identifier":
            n = text(node, src)
            if n in env:
                return env[n]
            if "$inst" in env and n in env["$inst"].assigns:
                return env["$inst"].assigns[n]
            if cls is not None:
                v = self.class_const(cls, n)
                if v is not None:
                    return v
            if cls is not None:
                chain, _ = self.idx.chain(cls.name)
                for c in chain:
                    if c.is_enum and n in c.enum_consts:
                        o = self.enum_value(c, n)
                        if o is not None:
                            return o
                    if n in c.static_fields:
                        return {"ref": "%s.%s" % (c.name, n)}
            if re.fullmatch(r"field_\d+", n):
                return {"ref": "class_197." + n if cls is not None and self.is_block_class(cls) else "inherited." + n}
            return Unk("ident:" + n)
        if t == "field_access":
            return self.ev_field(node, env, cls)
        if t == "object_creation_expression":
            return self.ev_new(node, env, cls)
        if t == "ternary_expression":
            return Unk("ternary")
        if t == "method_invocation":
            nm = text(node.child_by_field_name("name"), src)
            obj = node.child_by_field_name("object")
            if nm == "method_3386" and "$inst" in env and (obj is None or obj.type == "this"):
                for c in reversed(env["$inst"].calls):
                    if c["m"] == "method_3376" and c["args"] and num(c["args"][0]):
                        return c["args"][0]
            if (obj is None or obj.type == "this") and "$inst" in env and env["$inst"].cls is not None and getattr(self, "_depth", 0) < 6:
                a = node.child_by_field_name("arguments")
                nargs = len(a.named_children) if a is not None else 0
                chain, _ = self.idx.chain(env["$inst"].cls.name)
                for c in chain:
                    for m in c.methods:
                        if text(m.child_by_field_name("name"), c.src) == nm and len(self.params_m(m, c)) == nargs == 0:
                            body = m.child_by_field_name("body")
                            if body is not None:
                                self._depth = getattr(self, "_depth", 0) + 1
                                try:
                                    r = self.eval_returns(body, {"$inst": env["$inst"]}, c)
                                    if r is not None:
                                        return r
                                finally:
                                    self._depth -= 1
            if obj is not None:
                ov = self.ev(obj, env, cls)
                if isinstance(ov, dict) and "patch_enum" in ov:
                    acc = PATCH_ENUMS[ov["patch_enum"]]["accessors"].get(nm)
                    if acc and acc in ov["fields"]:
                        return ov["fields"][acc]
            return Unk("call:" + nm)
        if t == "array_creation_expression":
            return Unk("array")
        if t == "this":
            return {"self": True}
        return Unk(t)

    def is_block_class(self, cls):
        chain, up = self.idx.chain(cls.name)
        return up == "class_197" or any(c.name == "BlockTemplate" for c in chain)

    def cur_src(self, cls):
        return cls.src if cls is not None else self._src

    _src = b""

    def class_const(self, cls, name):
        chain, _ = self.idx.chain(cls.name)
        for c in chain:
            if name in c.consts:
                return self.ev(c.consts[name], {}, c)
        return None

    def ev_field(self, node, env, cls):
        src = self.cur_src(cls)
        parts = []
        n = node
        while n is not None and n.type == "field_access":
            parts.append(text(n.child_by_field_name("field"), src))
            n = n.child_by_field_name("object")
        if n is None:
            return Unk("field")
        if n.type == "identifier":
            parts.append(text(n, src))
        elif n.type == "this":
            parts.append("this")
        else:
            return Unk("field_on:" + n.type)
        parts.reverse()
        # item / block id references
        if len(parts) == 3 and parts[2] in ITEM_ID_FIELDS:
            return {"item": parts[1] if parts[0] == "BTWItems" else parts[0] + "." + parts[1]}
        if len(parts) == 3 and parts[2] in BLOCK_ID_FIELDS:
            return {"block": parts[1] if parts[0] == "BTWBlocks" else parts[0] + "." + parts[1]}
        if len(parts) == 2 and parts[0] == "this" and parts[1] in BLOCK_ID_FIELDS + ITEM_ID_FIELDS:
            return {"self": True}
        if len(parts) == 2 and parts[0] != "this" and self.idx.get(parts[0]) is None and cls is not None and parts[0] not in env:
            o = self.ev(node.child_by_field_name("object"), env, cls)
            if isinstance(o, dict) and "fields" in o:
                return o["fields"].get(parts[1], Unk("objfield"))
        if len(parts) == 2 and parts[0] == "this" and "$inst" in env:
            if parts[1] in env["$inst"].assigns:
                return env["$inst"].assigns[parts[1]]
            return Unk("this." + parts[1])
        if len(parts) == 2 and parts[0] in env and parts[1] in BLOCK_FIELD_ATTRS and isinstance(env[parts[0]], dict):
            o = env[parts[0]]
            nm = o.get("block") or (o.get("ref", "").split(".", 1)[-1] if o.get("ref", "").startswith("BTWBlocks.") else None)
            attr = BLOCK_FIELD_ATTRS[parts[1]]
            if nm in self.block_props and attr in self.block_props[nm] and self.block_props[nm][attr] is not None:
                return self.block_props[nm][attr]
            return {"derived_from": nm or o.get("ref") or "vanilla", "attr": attr}
        if len(parts) == 2 and parts[0] in env and isinstance(env[parts[0]], dict) and "fields" in env[parts[0]]:
            return env[parts[0]]["fields"].get(parts[1], Unk("objfield"))
        if len(parts) == 2 and parts[0] in PATCH_ENUMS:
            o = self.patch_enum_obj(parts[0], parts[1])
            if o is not None:
                return o
        # enum or static constant of an indexed class
        if len(parts) >= 2:
            ci = self.idx.get(parts[0])
            if ci is not None:
                obj = self.enum_value(ci, parts[1])
                if obj is not None:
                    if len(parts) == 2:
                        return obj
                    if len(parts) == 3 and isinstance(obj, dict) and "fields" in obj:
                        return obj["fields"].get(parts[2], Unk("objfield"))
                v = self.class_const(ci, parts[1])
                if v is not None and len(parts) == 2 and not is_unk(v) and not (isinstance(v, dict) and "new" in v):
                    return v
        return {"ref": ".".join(parts)}

    def enum_value(self, ci, name, depth=0):
        key = (ci.name, name)
        if key in self.enum_cache:
            return self.enum_cache[key]
        res = None
        if depth > 6:
            return None
        if name in ci.enum_consts and name not in ci.static_assigns:
            res = self.build_obj(ci, ci.enum_consts[name], name)
        elif name in ci.static_assigns:
            res = self.ev(ci.static_assigns[name], {}, ci)
            if isinstance(res, dict) and "enum" not in res:
                res = None
            elif isinstance(res, dict):
                res = {"enum": "%s.%s" % (ci.name, name), "fields": res["fields"]}
        elif name in ci.consts and ci.is_enum:
            n = ci.consts[name]
            if n.type == "identifier" and text(n, ci.src) != name:
                res = self.enum_value(ci, text(n, ci.src), depth + 1)
            elif n.type == "object_creation_expression":
                res = self.ev(n, {}, ci)
        self.enum_cache[key] = res
        return res

    def build_obj(self, ci, arg_nodes, name):
        args = [self.ev(a, {}, ci) for a in arg_nodes]
        inst = Inst(ci)
        env_fields = {}
        self.run_ctor(ci, args, inst, 0)
        env_fields.update(inst.assigns)
        return {"enum": "%s.%s" % (ci.name, name), "fields": env_fields}

    def ev_new(self, node, env, cls):
        src = self.cur_src(cls)
        ty = text(node.child_by_field_name("type"), src).split("<")[0]
        a = node.child_by_field_name("arguments")
        args = [self.ev(x, env, cls) for x in a.named_children] if a is not None else []
        if ty == "class_1071":  # ItemStack
            st = {"item": args[0] if args else Unk("stack")}
            if len(args) > 1:
                st["count"] = args[1]
            if len(args) > 2:
                st["meta"] = args[2]
            return {"stack": st}
        ci = self.idx.get(ty)
        if ci is not None and ci.is_enum is False and ci.consts is not None and len(ci.ctors) > 0 and self.is_value_class(ci):
            inst = Inst(ci)
            self.run_ctor(ci, args, inst, 0)
            return {"new": ty, "fields": inst.assigns}
        if ty in ("ModStepSound", "StoneStepSound", "GrassStepSound", "CropStepSound", "SquishStepSound"):
            return {"step_sound": ty, "args": args}
        if ci is not None and ci.is_enum:
            inst = Inst(ci)
            self.run_ctor(ci, args, inst, 0)
            return {"enum": "%s.?" % ty, "fields": inst.assigns}
        return {"new": ty, "args": args}

    def is_value_class(self, ci):
        # small data holders such as SoundType-like helpers: no behaviour of interest
        return False

    # --- constructor interpretation
    def pick_ctor(self, ci, args):
        cands = [c for c in ci.ctors if len(self.params(c, ci)) == len(args)]
        if not cands:
            return None
        if len(cands) > 1:
            ok = []
            for c in cands:
                good = True
                for (pt, _), a in zip(self.params(c, ci), args):
                    if is_unk(a) or isinstance(a, dict):
                        continue
                    if pt == "String" and not isinstance(a, str):
                        good = False
                    elif pt in ("int", "long", "short", "byte", "float", "double") and not num(a):
                        good = False
                    elif pt == "boolean" and not isinstance(a, bool):
                        good = False
                if good:
                    ok.append(c)
            cands = ok or cands
        return cands[0]

    def params(self, ctor, ci):
        out = []
        p = ctor.child_by_field_name("parameters")
        for fp in p.named_children if p is not None else []:
            if fp.type in ("formal_parameter", "spread_parameter"):
                nm = fp.child_by_field_name("name")
                ty = fp.child_by_field_name("type")
                out.append((text(ty, ci.src) if ty is not None else "", text(nm, ci.src) if nm is not None else ""))
        return out

    def run_ctor(self, ci, args, inst, depth):
        if depth > 12:
            inst.notes.append("depth")
            return
        inst.chain.append(ci.name)
        ctor = self.pick_ctor(ci, args)
        if ctor is None:
            if ci.ctors and not (not args and not ci.ctors):
                inst.notes.append("no ctor of %s with %d args" % (ci.name, len(args)))
            # implicit default ctor: super()
            self.run_super(ci, [], inst, depth)
            return
        env = {"$inst": inst}
        for (pt, pn), a in zip(self.params(ctor, ci), args):
            env[pn] = a
        body = ctor.child_by_field_name("body")
        explicit = None
        for st in body.named_children:
            if st.type == "explicit_constructor_invocation":
                explicit = st
                break
        if explicit is None:
            self.run_super(ci, [], inst, depth)
        self.exec_block(body, env, ci, inst, depth, False, explicit_handler=True)

    def run_super(self, ci, args, inst, depth):
        if ci.parent:
            pc = self.idx.get(ci.parent)
            if pc is not None:
                self.run_ctor(pc, args, inst, depth + 1)
            else:
                inst.unresolved_supers.append((ci.parent, args))
                if ci.parent == "class_1028" and len(args) == 4:
                    self.seed_armor(inst, args)
                if ci.parent == "class_1307" and len(args) == 2:
                    self.seed_wall(inst, args)

    def seed_wall(self, inst, args):
        """(inferred) vanilla BlockWall constructor copies hardness, resistance (/3) and step sound from the base block."""
        b = args[1]
        nm = b.get("block") or (b["ref"].split(".", 1)[-1] if isinstance(b, dict) and b.get("ref", "").startswith("BTWBlocks.") else None) if isinstance(b, dict) else None
        bp = self.block_props.get(nm)
        if bp and bp.get("hardness") is not None:
            inst.calls.append({"m": "method_442", "args": [bp["hardness"]], "via": "class_1307.<init> (inferred)", "cond": False})
            inst.calls.append({"m": "method_430", "args": [bp["stored_resistance"] / 3.0], "via": "class_1307.<init> (inferred)", "cond": False})

    def seed_armor(self, inst, args):
        """vanilla ItemArmor constructor as patched by BTW (read from the patch): durability = base[slot] * factor,
        damageReduceAmount = reduction[slot], max stack 1."""
        mat, slot = args[1], args[3]
        base = self.patch_enums.get("armor_base_durability")
        if isinstance(mat, dict) and "patch_enum" in mat and isinstance(slot, int) and base:
            f = mat["fields"]
            inst.calls.append({"m": "method_3376", "args": [base[slot] * f["durability_factor"]], "via": "class_1028.<init> (patch)", "cond": False})
            inst.assigns["field_4157"] = f["damage_reduction_by_slot"][slot]
            inst.assigns["field_4156"] = slot
            inst.assigns["field_4309"] = 1

    def exec_block(self, block, env, ci, inst, depth, cond, explicit_handler=False, via=None):
        for st in block.named_children:
            self.exec_stmt(st, env, ci, inst, depth, cond, explicit_handler, via)

    def exec_stmt(self, st, env, ci, inst, depth, cond, explicit_handler=False, via=None):
        src = ci.src
        t = st.type
        if t == "explicit_constructor_invocation" and explicit_handler:
            kind = text(st.children[0], src)
            a = [c for c in st.children if c.type == "argument_list"]
            args = [self.ev(x, env, ci) for x in a[0].named_children] if a else []
            if kind == "super":
                self.run_super(ci, args, inst, depth)
            else:  # this(...)
                c2 = self.pick_ctor_other(ci, args)
                if c2 is not None:
                    env2 = {"$inst": inst}
                    env2.update({pn: av for (pt, pn), av in zip(self.params(c2, ci), args)})
                    b2 = c2.child_by_field_name("body")
                    has_explicit = any(x.type == "explicit_constructor_invocation" for x in b2.named_children)
                    if not has_explicit:
                        self.run_super(ci, [], inst, depth)
                    self.exec_block(b2, env2, ci, inst, depth + 1, cond, explicit_handler=True, via=via)
        elif t == "expression_statement":
            self.exec_expr(st.named_children[0], env, ci, inst, depth, cond, via)
        elif t == "local_variable_declaration":
            for d in st.named_children:
                if d.type == "variable_declarator":
                    v = d.child_by_field_name("value")
                    env[text(d.child_by_field_name("name"), src)] = self.ev(v, env, ci) if v is not None else Unk("uninit")
        elif t == "block":
            self.exec_block(st, env, ci, inst, depth, cond, via=via)
        elif t == "if_statement":
            c = self.ev(st.child_by_field_name("condition"), env, ci)
            cons = st.child_by_field_name("consequence")
            alt = st.child_by_field_name("alternative")
            if c is True:
                self.exec_stmt(cons, env, ci, inst, depth, cond, via=via)
            elif c is False:
                if alt is not None:
                    self.exec_stmt(alt, env, ci, inst, depth, cond, via=via)
            else:
                self.exec_stmt(cons, dict(env), ci, inst, depth, True, via=via)
                if alt is not None:
                    self.exec_stmt(alt, dict(env), ci, inst, depth, True, via=via)
        elif t in ("for_statement", "enhanced_for_statement", "while_statement", "do_statement", "try_statement",
                   "switch_statement", "switch_expression", "synchronized_statement"):
            for sub in st.named_children:
                if sub.type == "block":
                    self.exec_block(sub, dict(env), ci, inst, depth, True, via=via)
                elif sub.type in ("switch_block", "catch_clause", "finally_clause"):
                    for sub2 in walk(sub):
                        if sub2.type == "block" and sub2.parent is not None and sub2.parent.type != "block":
                            self.exec_block(sub2, dict(env), ci, inst, depth, True, via=via)

    def pick_ctor_other(self, ci, args):
        return self.pick_ctor(ci, args)

    def exec_expr(self, e, env, ci, inst, depth, cond, via):
        src = ci.src
        if e.type == "assignment_expression":
            l = e.child_by_field_name("left")
            r = e.child_by_field_name("right")
            if l.type == "field_access" and text(l.child_by_field_name("object"), src) == "this":
                inst.assigns[text(l.child_by_field_name("field"), src)] = self.ev(r, env, ci)
            elif l.type == "identifier":
                inst.assigns[text(l, src)] = self.ev(r, env, ci)
            elif l.type == "array_access":
                inst.static_writes.append((text(l.child_by_field_name("array"), src), self.ev(r, env, ci), text(l.child_by_field_name("index"), src)[:40]))
            return
        if e.type == "method_invocation":
            base, calls = self.flatten(e, src)
            if base is None or base in ("this", "super", ""):
                for (name, anodes) in calls:
                    args = [self.ev(a, env, ci) for a in anodes]
                    inst.calls.append({"m": name, "args": args, "via": via, "cond": cond})
                    if depth < 10:
                        self.follow_helper(ci, name, args, inst, depth, cond)

    def follow_helper(self, ci, name, args, inst, depth, cond):
        """Step into BTW-defined helper methods so their nested calls are recorded."""
        chain, _ = self.idx.chain(inst.cls.name if inst.cls else ci.name)
        for c in chain:
            for m in c.methods:
                if text(m.child_by_field_name("name"), c.src) != name:
                    continue
                ps = self.params_m(m, c)
                if len(ps) != len(args):
                    continue
                body = m.child_by_field_name("body")
                if body is None:
                    return
                env = {"$inst": inst}
                env.update({pn: a for (pt, pn), a in zip(ps, args)})
                # only follow small setter-like helpers (<= 12 statements)
                if len(body.named_children) > 12:
                    return
                before = len(inst.calls)
                self.exec_block(body, env, c, inst, depth + 1, cond, via=name)
                return

    def eval_returns(self, body, env, c):
        """Value of a body made of a return statement, or a switch whose cases return. None if not that shape."""
        stmts = body.named_children
        for st in stmts:
            if st.type == "return_statement" and st.named_children:
                return self.ev(st.named_children[0], env, c)
            if st.type in ("switch_expression", "switch_statement"):
                cond = self.ev(st.child_by_field_name("condition"), env, c)
                blk = st.child_by_field_name("body")
                if is_unk(cond) or blk is None:
                    return None
                default = None
                for grp in blk.named_children:
                    labels = [x for x in grp.named_children if x.type == "switch_label"]
                    rest = [x for x in grp.named_children if x.type != "switch_label"]
                    vals = []
                    isdef = False
                    for lb in labels:
                        t = text(lb, c.src).strip()
                        if t.startswith("default"):
                            isdef = True
                        else:
                            for ch in lb.named_children:
                                vals.append(self.ev(ch, env, c))
                    ret = None
                    for x in rest:
                        if x.type == "return_statement" and x.named_children:
                            ret = self.ev(x.named_children[0], env, c)
                    if cond in vals:
                        return ret
                    if isdef:
                        default = ret
                return default
        return None

    def params_m(self, m, ci):
        out = []
        p = m.child_by_field_name("parameters")
        for fp in p.named_children if p is not None else []:
            if fp.type in ("formal_parameter", "spread_parameter"):
                nm = fp.child_by_field_name("name")
                ty = fp.child_by_field_name("type")
                out.append((text(ty, ci.src) if ty is not None else "", text(nm, ci.src)))
        return out

    def flatten(self, node, src):
        """method_invocation chain -> (base_text, [(name, [arg nodes])...]) in call order."""
        calls = []
        n = node
        while True:
            while n is not None and n.type in ("parenthesized_expression", "cast_expression"):
                n = n.named_children[-1] if n.type == "cast_expression" else n.named_children[0]
            if n is not None and n.type == "method_invocation":
                a = n.child_by_field_name("arguments")
                calls.append((text(n.child_by_field_name("name"), src), list(a.named_children) if a is not None else []))
                n = n.child_by_field_name("object")
                if n is None:
                    return "", list(reversed(calls))
                continue
            break
        base = None
        if n is not None:
            if n.type == "this":
                base = "this"
            elif n.type == "identifier":
                base = text(n, src)
            elif n.type == "object_creation_expression":
                base = "new"
            else:
                base = text(n, src)[:40]
        return base, list(reversed(calls))


# ------------------------------------------------------------------ semantic tables
# (inferred) Fabric intermediary names of vanilla 1.6.4 Block methods, from how BTW calls them.
BLOCK_METHODS = {
    "method_442": "hardness",          # setHardness
    "method_430": "resistance",        # setResistance
    "method_393": "light_value",       # setLightValue (0.0 to 1.0 float)
    "method_462": "light_opacity",     # setLightOpacity (0..255)
    "method_401": "step_sound",        # setStepSound
    "method_440": "ticks_randomly",    # setTickRandomly
    "method_433": "translation_key",   # setUnlocalizedName
    "method_5546": "texture",          # setTextureName
    "method_406": "creative_tab",      # setCreativeTab
}
ITEM_METHODS = {
    "method_3365": "translation_key",  # setUnlocalizedName
    "method_3348": "creative_tab",     # setCreativeTab
    "method_6325": "texture",          # setTextureName
    "method_3373": "max_stack_size",   # setMaxStackSize
    "method_3376": "max_damage",       # setMaxDamage (durability)
}
ITEM_ASSIGNS = {"field_4309": "max_stack_size"}  # Item.maxStackSize written directly (ToolItem does this)
MAPPING_NOTES = {
    "block": BLOCK_METHODS,
    "item": ITEM_METHODS,
    "item_assigns": ITEM_ASSIGNS,
    "ids": {"block_id_field": "field_466", "item_id_field": "field_4308"},
}
# Vanilla super constructors that are not decompiled (parameter names are (inferred) from BTW's own FoodItem).
VANILLA_CTOR_HINTS = {
    "class_1065": ("id", "hunger_healed", "saturation_modifier", "wolf_meat", "zombies_consume"),   # ItemFood
    "class_1028": ("id", "armor_material", "render_index", "armor_type"),                           # ItemArmor
    "class_1096": ("id",),
    "class_1101": ("id", "tool_material"),                                                          # ItemSword                                                                           # ItemBlock
}
BOOL_TOOLS = {
    "setPicksEffectiveOn": "pickaxe",
    "setAxesEffectiveOn": "axe",
    "setShovelsEffectiveOn": "shovel",
    "setChiselsEffectiveOn": "chisel",
    "setAxesEfficientOn": "axe_efficient",
    "setHoesEffectiveOn": "hoe",
}
RENDER_RE = re.compile(r"^(render|initModels|registerIcons|getIcon)")
NOISE_DYNAMIC_RE = re.compile(r"^(render|init|get(Facing|Is[A-Z]|Subtype|Strata|Orientation|Direction|Growth|Height|Damage|Hardening|Fuel|Cook|Burn|Decay|Power|Weeds|Planter|Block(Bounds|Model)|Axis|Extends|Has|Combined|Fixed)|set[A-Z]|toggle|rotate|is(Lit|On|Sparse|Stair|Mortared|Fully|IAligned|Facing|Redstone|Block(On|Glowing)|Detector|Entity|Current|Fertilized|Gear)|on[A-Z].*Rotated)")


# (inferred) vanilla Block step sound statics, from which BTW blocks use them (wood blocks, stone blocks, wool slab ...).
SOUND_NAMES = {
    "field_484": "wood", "field_485": "gravel", "field_486": "grass", "field_487": "stone",
    "field_488": "metal", "field_489": "glass", "field_490": "cloth", "field_491": "sand",
}


def expand_stat(v):
    if isinstance(v, dict) and "patch_enum" in v:
        return {"enum": "%s.%s" % (v["patch_enum"], v["name"]), **v["fields"], "evidence": "read from patch bytecode"}
    if isinstance(v, dict) and "ref" in v:
        m = re.search(r"field_\d+$", v["ref"])
        if m and m.group(0) in SOUND_NAMES and v["ref"].split(".")[0] in ("class_197", "inherited"):
            return {"vanilla_step_sound": SOUND_NAMES[m.group(0)], "ref": v["ref"], "evidence": "inferred"}
    """Give enum-like values a compact, readable form."""
    if isinstance(v, dict) and "enum" in v:
        return {"enum": v["enum"], **{k: x for k, x in v["fields"].items() if num(x) or isinstance(x, (bool, str))}}
    return v


class Extractor:
    def __init__(self, idx):
        self.idx = idx
        self.ev = Evaluator(idx)

    # --- class-level constants and drop analysis
    def analyse_class_chain(self, cname):
        chain, unresolved_parent = self.idx.chain(cname)
        consts, dynamic, drops, vanilla_dyn = {}, set(), {}, set()
        self._meta_tables = {}
        for c in reversed(chain):  # base first, derived overrides
            for m in c.methods:
                name = text(m.child_by_field_name("name"), c.src)
                body = m.child_by_field_name("body")
                if body is None:
                    continue
                params = self.ev.params_m(m, c)
                stmts = body.named_children
                is_const = False
                if len(stmts) == 1 and stmts[0].type == "return_statement" and stmts[0].named_children:
                    v = self.ev.ev(stmts[0].named_children[0], {}, c)
                    if not is_unk(v) and not (isinstance(v, dict) and "ref" in v and False):
                        is_const = True
                        if not RENDER_RE.match(name):
                            consts[name] = {"value": expand_stat(v), "in": c.name, "params": len(params)}
                            dynamic.discard(name)
                if not is_const and not RENDER_RE.match(name):
                    consts.pop(name, None)
                    self._meta_tables.pop(name, None)
                    mt = self.meta_cases(m, c)
                    if mt is not None:
                        mt["in"] = c.name
                        self._meta_tables[name] = mt
                    if name.startswith("method_"):
                        vanilla_dyn.add(name)
                    elif not NOISE_DYNAMIC_RE.match(name):
                        dynamic.add(name)
                # drops and item spawns
                found = self.find_drops(body, c)
                if found:
                    drops[name] = {"items": found, "in": c.name}
                elif name in drops and drops[name]["in"] != c.name:
                    pass
        self.last_meta_tables = dict(self._meta_tables)
        return consts, sorted(dynamic), drops, sorted(vanilla_dyn), unresolved_parent

    # --- metadata-dependent constant returns, e.g. `return meta == 10 ? 6.0F : super.x()`
    def meta_vars(self, m, c):
        names = set()
        for (pt, pn) in self.ev.params_m(m, c):
            if pt == "int" and re.search(r"(?i)^(i?meta(data)?|damage|iItemDamage)$", pn):
                names.add(pn)
        body = m.child_by_field_name("body")
        for n in walk(body):
            if n.type == "variable_declarator":
                v = n.child_by_field_name("value")
                if v is not None and v.type == "method_invocation" and text(v.child_by_field_name("name"), c.src) == "method_3777":
                    names.add(text(n.child_by_field_name("name"), c.src))
        return names

    def parse_cond(self, node, mv, c):
        """-> ("in", set) / ("not_in", set) / None"""
        src = c.src
        while node.type == "parenthesized_expression":
            node = node.named_children[0]
        if node.type == "binary_expression":
            op = text(node.child_by_field_name("operator"), src)
            l, r = node.child_by_field_name("left"), node.child_by_field_name("right")
            if op in ("==", "!="):
                for a, b in ((l, r), (r, l)):
                    if a.type == "identifier" and text(a, src) in mv:
                        v = self.ev.ev(b, {}, c)
                        if isinstance(v, int) and not isinstance(v, bool):
                            return ("in" if op == "==" else "not_in", {v})
            if op == "||":
                a, b = self.parse_cond(l, mv, c), self.parse_cond(r, mv, c)
                if a and b and a[0] == "in" and b[0] == "in":
                    return ("in", a[1] | b[1])
            if op == "&&":
                a, b = self.parse_cond(l, mv, c), self.parse_cond(r, mv, c)
                if a and b and a[0] == "not_in" and b[0] == "not_in":
                    return ("not_in", a[1] | b[1])
        return None

    def leaf_value(self, node, c):
        if node.type == "method_invocation" and text(node, c.src).startswith("super."):
            return "super"
        v = self.ev.ev(node, {}, c)
        if is_unk(v):
            return {"unresolved": v.why}
        return jsonable(expand_stat(v))

    def collect(self, stmts, mv, c, out, path_fail):
        """Walk statements in order. out gets (cond, value). Returns True if the walk always returns."""
        for st in stmts:
            t = st.type
            if t == "return_statement":
                if not st.named_children:
                    return True
                self.collect_expr(st.named_children[0], mv, c, out, path_fail)
                return True
            if t == "if_statement":
                cond = self.parse_cond(st.child_by_field_name("condition"), mv, c)
                if cond is None:
                    path_fail.append("cond")
                    return False
                cons = st.child_by_field_name("consequence")
                alt = st.child_by_field_name("alternative")
                sub = []
                r1 = self.collect(cons.named_children if cons.type == "block" else [cons], mv, c, sub, path_fail)
                for (cc, v) in sub:
                    out.append((cond if cc == "any" else None, v) if cc == "any" else (None, v))
                if not r1:
                    path_fail.append("fallthrough")
                    return False
                if alt is not None:
                    sub2 = []
                    r2 = self.collect(alt.named_children if alt.type == "block" else [alt], mv, c, sub2, path_fail)
                    inv = ("not_in" if cond[0] == "in" else "in", cond[1])
                    for (cc, v) in sub2:
                        out.append((inv if cc == "any" else cc, v))
                    return r2
                # rest of the statements run when cond is false: mark by inversion
                inv = ("not_in" if cond[0] == "in" else "in", cond[1])
                rest = []
                r3 = self.collect(stmts[stmts.index(st) + 1:], mv, c, rest, path_fail)
                for (cc, v) in rest:
                    out.append((inv if cc == "any" else cc, v))
                return r3
            if t in ("expression_statement", "local_variable_declaration"):
                continue
            if t == "switch_statement" or t == "switch_expression":
                path_fail.append("switch")
                return False
            path_fail.append(t)
            return False
        return False

    def collect_expr(self, e, mv, c, out, path_fail):
        while e.type == "parenthesized_expression":
            e = e.named_children[0]
        if e.type == "ternary_expression":
            cond = self.parse_cond(e.child_by_field_name("condition"), mv, c)
            if cond is None:
                path_fail.append("tcond")
                return
            inv = ("not_in" if cond[0] == "in" else "in", cond[1])
            a, b = [], []
            self.collect_expr(e.child_by_field_name("consequence"), mv, c, a, path_fail)
            self.collect_expr(e.child_by_field_name("alternative"), mv, c, b, path_fail)
            for (cc, v) in a:
                out.append((cond if cc == "any" else cc, v))
            for (cc, v) in b:
                out.append((inv if cc == "any" else cc, v))
            return
        out.append(("any", self.leaf_value(e, c)))

    def meta_cases(self, m, c):
        mv = self.meta_vars(m, c)
        if not mv:
            return None
        body = m.child_by_field_name("body")
        out, fail = [], []
        self.collect(body.named_children, mv, c, out, fail)
        if fail or not out:
            return None
        by, default = {}, None
        for cond, v in out:
            if cond is None or cond == "any":
                default = v if default is None else default
            elif cond[0] == "in":
                for k in sorted(cond[1]):
                    by.setdefault(str(k), v)
            else:
                default = v if default is None else default
        if not by:
            return None
        return {"by_metadata": by, "default": default}

    def find_drops(self, body, c):
        out = []
        for n in walk(body):
            if n.type == "method_invocation":
                nm = text(n.child_by_field_name("name"), c.src)
                a = n.child_by_field_name("arguments")
                args = list(a.named_children) if a is not None else []
                if nm == "dropItemsIndividually" and len(args) >= 8:
                    vals = [self.ev.ev(x, {}, c) for x in args[4:8]]
                    out.append({"via": nm, "item": jsonable(vals[0]), "count": jsonable(vals[1]), "meta": jsonable(vals[2]), "chance": "param" if is_unk(vals[3]) else jsonable(vals[3])})
                elif nm in ("method_422",) and len(args) == 5:
                    v = self.ev.ev(args[4], {}, c)
                    if isinstance(v, dict) and "stack" in v:
                        out.append({"via": "spawn_stack", **jsonable(v["stack"])})
                    elif not is_unk(v):
                        out.append({"via": "spawn_stack", "stack": jsonable(v)})
                    else:
                        out.append({"via": "spawn_stack", "stack": {"unresolved": v.why}})
            elif n.type == "object_creation_expression":
                ty = text(n.child_by_field_name("type"), c.src)
                if ty == "class_1071":
                    v = self.ev.ev(n, {}, c)
                    st = v["stack"]
                    # skip stacks that are direct arguments of method_422 (already recorded)
                    p = n.parent
                    if p is not None and p.type == "argument_list" and p.parent is not None and p.parent.type == "method_invocation" and text(p.parent.child_by_field_name("name"), c.src) == "method_422":
                        continue
                    out.append({"via": "new_stack", **jsonable(st)})
        # de-duplicate keeping order
        seen, res = set(), []
        for d in out:
            k = json.dumps(d, sort_keys=True)
            if k not in seen:
                seen.add(k)
                res.append(d)
        return res

    # --- instance instantiation
    def instantiate(self, base_node, chain_calls, ci_ctx):
        """base_node: object_creation_expression. returns (Inst, class_name)"""
        src = ci_ctx.src
        ty = text(base_node.child_by_field_name("type"), src).split("<")[0]
        a = base_node.child_by_field_name("arguments")
        args = [self.ev.ev(x, {}, ci_ctx) for x in a.named_children] if a is not None else []
        ci = self.idx.get(ty)
        inst = Inst(ci)
        inst.class_name = ty
        inst.ctor_args = args
        if ci is None:
            inst.unresolved_supers.append((ty, args))
            inst.chain.append(ty)
        else:
            self.ev.run_ctor(ci, args, inst, 0)
        for (name, anodes) in chain_calls:
            cargs = [self.ev.ev(x, {}, ci_ctx) for x in anodes]
            inst.calls.append({"m": name, "args": cargs, "via": None, "cond": False, "chain": True})
            if ci is not None:
                self.ev.follow_helper(ci, name, cargs, inst, 0, False)
        return inst

    def derive(self, inst, kind):
        """Calls -> named properties (last write wins), keeping provenance minimal."""
        table = BLOCK_METHODS if kind == "block" else ITEM_METHODS
        props, tools, flags, unmapped, other = {}, {}, {}, {}, {}
        conditional = {}
        for c in inst.calls:
            m, a = c["m"], c["args"]
            tgt = props
            if c.get("cond"):
                tgt = conditional
            if m in table:
                tgt[table[m]] = jsonable(expand_stat(a[0])) if a else True
            elif m in BOOL_TOOLS:
                tools[BOOL_TOOLS[m]] = (a[0] if a and isinstance(a[0], bool) else True)
            elif m == "setFireProperties":
                if len(a) == 2 and num(a[0]) and num(a[1]):
                    tgt["flammability"] = {"chanceToEncourageFire": a[0], "abilityToCatchFire": a[1]}
                else:
                    tgt["flammability"] = jsonable(expand_stat(a[0])) if a else None
            elif m in ("setfurnaceburntime", "setFurnaceBurnTime"):
                v = a[0] if a else None
                if isinstance(v, dict) and "enum" in v:
                    v = expand_stat(v)
                tgt["furnace_burn_time"] = jsonable(v)
            elif m in ("setBuoyant", "setNonBuoyant", "setNeutralBuoyant"):
                tgt["buoyancy"] = {"setBuoyant": "buoyant", "setNonBuoyant": "non_buoyant", "setNeutralBuoyant": "neutral"}[m]
            elif m == "setBuoyancy":
                tgt["buoyancy"] = jsonable(a[0]) if a else None
            elif m in ("hideFromEMI",):
                flags["hidden_from_recipe_viewer"] = True
            elif m in ("setIncineratedInCrucible",):
                flags["incinerated_in_crucible"] = True
            elif m == "setMobsCantSpawnOn":
                flags["mobs_cant_spawn_on"] = True
            else:
                k = m
                rec = [jsonable(x) for x in a]
                if m.startswith("method_"):
                    unmapped.setdefault(k, [])
                    if rec not in unmapped[k]:
                        unmapped[k].append(rec)
                else:
                    other.setdefault(k, [])
                    if rec not in other[k]:
                        other[k].append(rec)
        for k, v in inst.assigns.items():
            if kind == "item" and k in ITEM_ASSIGNS:
                props.setdefault(ITEM_ASSIGNS[k], jsonable(v))
        return props, tools, flags, unmapped, other, conditional


# ------------------------------------------------------------------ driver
def load_index():
    roots = [(WORK / "src", "btw"), (WORK / "src-api", "api")]
    for r, _ in roots:
        if not r.exists():
            sys.exit("missing %s: run tools/extract_blocks_items.sh" % r)
    return Index(roots)


def find_method(ci, name):
    for m in ci.methods:
        if text(m.child_by_field_name("name"), ci.src) == name:
            return m
    return None


def registry_rows(path):
    rows = []
    with open(path) as f:
        next(f)
        for line in f:
            p = line.rstrip("\n").split("\t")
            if len(p) >= 3:
                rows.append({"status": p[0], "field": p[1], "type": p[2]})
    return rows


def assignments(ex, ci, method_name):
    """Yield (field, base_node, chain_calls, cast) for each `field = <chain>;` in a method."""
    m = find_method(ci, method_name)
    out = []
    body = m.child_by_field_name("body")
    for st in body.named_children:
        if st.type != "expression_statement":
            continue
        e = st.named_children[0]
        if e.type != "assignment_expression":
            continue
        l = e.child_by_field_name("left")
        r = e.child_by_field_name("right")
        lt = text(l, ci.src)
        if l.type == "array_access":
            out.append((lt, None, [], r, True))
            continue
        # flatten the right side
        n = r
        calls = []
        while True:
            while n.type in ("parenthesized_expression", "cast_expression"):
                n = n.named_children[-1] if n.type == "cast_expression" else n.named_children[0]
            if n.type == "method_invocation":
                a = n.child_by_field_name("arguments")
                calls.append((text(n.child_by_field_name("name"), ci.src), list(a.named_children) if a is not None else []))
                n = n.child_by_field_name("object")
                if n is None:
                    break
                continue
            break
        calls.reverse()
        out.append((lt.replace("BTWBlocks.", "").replace("BTWItems.", ""), n, calls, r, False))
    return out


def build_entries(ex, idx, ci_name, method_name, kind, registry):
    ci = idx.get(ci_name)
    entries = {}
    skipped = []
    for (field, base, calls, rnode, is_arr) in assignments(ex, ci, method_name):
        if is_arr or base is None or base.type != "object_creation_expression":
            skipped.append(field)
            continue
        inst = ex.instantiate(base, calls, ci)
        entries[field] = inst
        if kind == "block":
            props = ex.derive(inst, "block")[0]
            stored = 0.0
            for c in inst.calls:
                if c["m"] == "method_442" and c["args"] and num(c["args"][0]):
                    stored = max(stored, c["args"][0] * 5.0)
                if c["m"] == "method_430" and c["args"] and num(c["args"][0]):
                    stored = c["args"][0] * 3.0
            mat = None
            for sup, a in inst.unresolved_supers:
                if len(a) >= 2:
                    mat = jsonable(a[1])
            ex.ev.block_props[field] = {"hardness": props.get("hardness"), "stored_resistance": stored, "step_sound": props.get("step_sound"), "material": mat}
    return entries, skipped


def block_record(ex, idx, field, inst, row_type):
    props, tools, flags, unmapped, other, cond = ex.derive(inst, "block")
    cname = inst.class_name
    consts, dyn, drops, vdyn, unres = ex.analyse_class_chain(cname) if idx.get(cname) else ({}, [], {}, [], cname)
    mt = dict(getattr(ex, "last_meta_tables", {})) if idx.get(cname) else {}
    bid = inst.ctor_args[0] if inst.ctor_args and isinstance(inst.ctor_args[0], int) else None
    chain, _ = idx.chain(cname)
    rec = {
        "name": field,
        "id": bid,
        "class": cname,
        "source": "btw.block.BTWBlocks / " + (chain[0].pkg + "." + chain[0].name if chain else cname),
        "class_chain": [c.name for c in chain],
        "vanilla_or_unresolved_parent": inst.unresolved_supers[0][0] if inst.unresolved_supers else None,
    }
    mat = None
    for sup, args in inst.unresolved_supers:
        for a in args:
            if isinstance(a, dict) and "ref" in a and (a["ref"].startswith("class_63.") or a["ref"].endswith("Material")):
                mat = jsonable(a)
    if mat is None:
        mat = {"unresolved": "fixed inside vanilla parent %s" % (inst.unresolved_supers[0][0] if inst.unresolved_supers else "?")}
    rec["material"] = mat
    rec["properties"] = props
    stored = 0.0
    for c in inst.calls:
        if c["m"] == "method_442" and c["args"] and num(c["args"][0]):
            stored = max(stored, c["args"][0] * 5.0)
        if c["m"] == "method_430" and c["args"] and num(c["args"][0]):
            stored = c["args"][0] * 3.0
    if "hardness" in props:
        rec["explosion_resistance_inferred"] = round(stored / 5.0, 4)
    else:
        vd = {"workbench": 2.5, "chest": 2.5, "web": 4.0}.get(field, 0.0)
        rec["properties_inferred"] = {"hardness": vd, "evidence": "inferred: no setHardness call in BTW code; "
                                      + ("vanilla 1.6.4 constructor value" if field in ("workbench", "chest", "web") else "Block default 0.0")}
    if cond:
        rec["conditional_properties"] = cond
    if tools:
        rec["tools_effective"] = tools
    if flags:
        rec["flags"] = flags
    hv = {k: v["value"] for k, v in consts.items() if k in ("getHarvestToolLevel", "getEfficientToolLevel", "getRequiredToolLevelForOre", "getUberToolLevel")}
    if hv:
        rec["tool_levels"] = {
            "harvest_level": hv.get("getHarvestToolLevel"),
            "efficient_level": hv.get("getEfficientToolLevel"),
            "ore_required_level": hv.get("getRequiredToolLevelForOre"),
            "uber_level": hv.get("getUberToolLevel"),
        }
        rec["tool_levels"] = {k: v for k, v in rec["tool_levels"].items() if v is not None}
    if "getHarvestToolLevel" in mt:
        rec.setdefault("tool_levels", {})["harvest_level"] = {k: v for k, v in mt["getHarvestToolLevel"].items() if k != "in"}
    elif "getHarvestToolLevel" in dyn:
        rec.setdefault("tool_levels", {})["harvest_level"] = {"unresolved": "dynamic, not a plain metadata table"}
    if "getEfficientToolLevel" in mt:
        rec.setdefault("tool_levels", {})["efficient_level"] = {k: v for k, v in mt["getEfficientToolLevel"].items() if k != "in"}
    rec["constant_overrides"] = {k: v["value"] for k, v in sorted(consts.items()) if k not in ("getHarvestToolLevel", "getEfficientToolLevel", "getRequiredToolLevelForOre", "getUberToolLevel")}
    rec["dynamic_overrides"] = [d for d in dyn if d not in mt]
    rec["vanilla_named_overrides"] = [d for d in vdyn if d not in mt]
    meta_over = {k: {kk: vv for kk, vv in v.items() if kk != "in"} for k, v in sorted(mt.items())}
    if meta_over:
        rec["metadata_overrides"] = meta_over
    if drops:
        rec["drops"] = {k: v["items"] for k, v in sorted(drops.items())}
    if other:
        rec["other_calls"] = other
    if unmapped:
        rec["unmapped_vanilla_calls"] = unmapped
    if inst.static_writes:
        rec["static_array_writes"] = [{"target": t, "value": jsonable(v)} for t, v, i in inst.static_writes]
    if inst.notes:
        rec["notes"] = inst.notes
    rec["ctor_args"] = [jsonable(a) for a in inst.ctor_args[1:]]
    rec["registry_type"] = row_type
    return rec


def item_record(ex, idx, field, inst, row_type):
    props, tools, flags, unmapped, other, cond = ex.derive(inst, "item")
    cname = inst.class_name
    consts, dyn, drops, vdyn, unres = ex.analyse_class_chain(cname) if idx.get(cname) else ({}, [], {}, [], cname)
    mt = dict(getattr(ex, "last_meta_tables", {})) if idx.get(cname) else {}
    iid = inst.ctor_args[0] if inst.ctor_args and isinstance(inst.ctor_args[0], int) else None
    chain, _ = idx.chain(cname)
    rec = {
        "name": field,
        "id": iid,
        "class": cname,
        "source": "btw.item.BTWItems / " + (chain[0].pkg + "." + chain[0].name if chain else cname),
        "class_chain": [c.name for c in chain],
        "vanilla_or_unresolved_parent": inst.unresolved_supers[0][0] if inst.unresolved_supers else None,
    }
    rec["properties"] = props
    if cond:
        rec["conditional_properties"] = cond
    # food
    for sup, args in inst.unresolved_supers:
        hints = VANILLA_CTOR_HINTS.get(sup)
        if hints and sup == "class_1065":
            vals = {n: jsonable(a) for n, a in zip(hints, args)}
            vals.pop("id", None)
            rec["food"] = vals
        elif hints and sup == "class_1028":
            vals = {n: jsonable(expand_stat(a)) for n, a in zip(hints, args)}
            vals.pop("id", None)
            rec["armor_super"] = vals
        elif hints and sup == "class_1101":
            tm = expand_stat(args[1]) if len(args) > 1 else None
            if isinstance(tm, dict) and "enum" in tm:
                rec["tool"] = {"tool_class": "sword", "material": tm["enum"].split(".")[-1],
                               **{k: tm.get(k) for k in ("harvest_level", "max_uses", "efficiency", "damage_bonus", "enchantability", "infernal_max_enchantment_cost", "infernal_max_num_enchants")},
                               "damage_vs_entity": 4.0 + tm["damage_bonus"],
                               "note": "(inferred) vanilla ItemSword rule: 4 + material damage bonus; durability = max_uses"}
                props.setdefault("max_damage", tm["max_uses"])
    # armor / tool constructor facts (BTW ArmorItem and ToolItem declare their own fields)
    chain_names = [c.name for c in chain]
    SLOTS = ["helmet", "chestplate", "leggings", "boots"]
    if "armorWeight" in inst.assigns:
        sup = rec.get("armor_super") or {}
        mat = sup.get("armor_material")
        slot = sup.get("armor_type")
        arm = {"slot": SLOTS[slot] if isinstance(slot, int) and 0 <= slot < 4 else slot,
               "weight": jsonable(inst.assigns.get("armorWeight")),
               "knockback_resistance": jsonable(inst.assigns.get("knockbackResistance"))}
        if isinstance(mat, dict) and "enum" in mat:
            arm["material"] = mat["enum"].split(".")[-1]
            arm["material_durability_factor"] = mat.get("durability_factor")
            red = mat.get("damage_reduction_by_slot")
            if red is not None and isinstance(slot, int):
                arm["damage_reduction_points"] = inst.assigns.get("field_4157", red[slot])
            arm["material_enchantability"] = mat.get("enchantability")
        else:
            arm["material"] = mat
        arm["durability"] = props.get("max_damage", {"unresolved": "set by vanilla ItemArmor from material (not read)"})
        rec["armor"] = arm
        rec.pop("armor_super", None)
    if "toolMaterial" in inst.assigns and "tool" not in rec:
        tm = expand_stat(inst.assigns["toolMaterial"])
        kind = next((k for k, n in (("pickaxe", "PickaxeItem"), ("axe", "AxeItem"), ("shovel", "ShovelItem"), ("hoe", "HoeItem"), ("sword", "SwordItem")) if n in chain_names), None)
        tool = {"tool_class": kind}
        if isinstance(tm, dict) and "enum" in tm:
            tool["material"] = tm["enum"].split(".")[-1]
            for k in ("harvest_level", "max_uses", "efficiency", "damage_bonus", "enchantability", "infernal_max_enchantment_cost", "infernal_max_num_enchants"):
                tool[k] = tm.get(k)
        else:
            tool["material"] = jsonable(tm)
        if "damageVsEntity" in inst.assigns:
            tool["damage_vs_entity"] = jsonable(inst.assigns["damageVsEntity"])
        rec["tool"] = tool
    if "food" in rec:
        fx = []
        for m, args in list(unmapped.items()):
            if m == "method_3335":
                for al in args:
                    fx.append({"potion": al[0], "duration": al[1], "amplifier": al[2], "probability": al[3]})
                unmapped.pop(m)
            if m == "method_3340":
                rec["food"]["always_edible"] = True
                unmapped.pop(m)
        if fx:
            rec["food"]["effects"] = fx
    if flags:
        rec["flags"] = flags
    rec["constant_overrides"] = {k: v["value"] for k, v in sorted(consts.items())}
    rec["dynamic_overrides"] = [d for d in dyn if d not in mt]
    rec["vanilla_named_overrides"] = [d for d in vdyn if d not in mt]
    meta_over = {k: {kk: vv for kk, vv in v.items() if kk != "in"} for k, v in sorted(mt.items())}
    if meta_over:
        rec["metadata_overrides"] = meta_over
    if drops:
        rec["spawned_stacks"] = {k: v["items"] for k, v in sorted(drops.items())}
    if other:
        rec["other_calls"] = other
    if unmapped:
        rec["unmapped_vanilla_calls"] = unmapped
    if inst.notes:
        rec["notes"] = inst.notes
    rec["ctor_args"] = [jsonable(a) for a in inst.ctor_args[1:]]
    rec["registry_type"] = row_type
    return rec


def static_declarations(idx, cname):
    """Static field declarations (name, type) of a class, to match against registry rows."""
    ci = idx.get(cname)
    out = {}
    body = ci.node.child_by_field_name("body")
    for ch in body.named_children:
        if ch.type == "field_declaration":
            ty = text(ch.child_by_field_name("type"), ci.src)
            for d in ch.named_children:
                if d.type == "variable_declarator":
                    nm = text(d.child_by_field_name("name"), ci.src)
                    v = d.child_by_field_name("value")
                    out[nm] = (ty, v)
    return out


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--out", default=str(ROOT / "data"))
    ap.add_argument("--only", choices=["blocks", "items", "both"], default="both")
    a = ap.parse_args()
    out = Path(a.out)
    out.mkdir(parents=True, exist_ok=True)
    idx = load_index()
    ex = Extractor(idx)
    ex.ev._src = b""
    enums, err = read_patch_enums(WORK / "jar" / "output-server-release.patch")
    ex.ev.patch_enums = enums
    if err:
        print("WARNING:", err)
    print("patch enums read:", {k: len(v) for k, v in enums.items()})
    reg_b = registry_rows(ROOT / "docs/features/registry-blocks.tsv")
    reg_i = registry_rows(ROOT / "docs/features/registry-items.tsv")
    report = {"dups": sorted(set(idx.dups))}

    if a.only in ("blocks", "both"):
        bci = idx.get("BTWBlocks")
        decls = static_declarations(idx, "BTWBlocks")
        entries, skipped = build_entries(ex, idx, "BTWBlocks", "instantiateModBlocks", "block", reg_b)
        # candle array: genCandleBlock is called in a loop elsewhere (see notes)
        blocks, materials, sounds, missing = [], [], [], []
        for r in reg_b:
            f = r["field"]
            ty, init = decls.get(f, (None, None))
            if f in entries:
                blocks.append(block_record(ex, idx, f, entries[f], r["type"]))
            elif r["type"] == "net.minecraft.class_63":
                materials.append(material_record(ex, idx, f, init, bci))
            elif r["type"] == "net.minecraft.class_200":
                sounds.append(sound_record(ex, idx, f, init, bci))
            else:
                missing.append({"field": f, "type": r["type"], "declared": ty is not None})
        # coloredCandle: expand from the generator
        candle = candle_records(ex, idx, bci, entries)
        if candle:
            missing = [m for m in missing if m["field"] != "coloredCandle"]
            blocks.extend(candle)
        data = {
            "meta": meta("blocks", "BTWBlocks.instantiateModBlocks + btw.block.blocks.* (+ api.block.*)", reg_b),
            "mapping_assumptions": MAPPING_NOTES,
            "materials": materials,
            "step_sounds": sounds,
            "blocks": blocks,
            "registry_rows_not_extracted": missing,
        }
        data["meta"]["counts"] = {"registry_rows": len(reg_b), "block_records": len(blocks), "materials": len(materials),
                                  "step_sounds": len(sounds), "not_extracted": len(missing),
                                  "other_assignments_skipped": skipped}
        (out / "blocks.json").write_text(dump(data))
        print("blocks: %d records, %d materials, %d sounds, %d missing" % (len(blocks), len(materials), len(sounds), len(missing)))

    if a.only in ("items", "both"):
        entries, skipped = build_entries(ex, idx, "BTWItems", "instantiateModItems", "item", reg_i)
        decls = static_declarations(idx, "BTWItems")
        items, missing = [], []
        for r in reg_i:
            f = r["field"]
            if f in entries:
                items.append(item_record(ex, idx, f, entries[f], r["type"]))
            else:
                ty, init = decls.get(f, (None, None))
                missing.append({"field": f, "type": r["type"], "declared": ty is not None})
        bi = block_items(ex, idx)
        data = {
            "meta": meta("items", "BTWItems.instantiateModItems + btw.item.items.* (+ api.item.items.*)", reg_i),
            "mapping_assumptions": MAPPING_NOTES,
            "tool_materials": {k: {kk: vv for kk, vv in v.items() if kk != "ordinal"} for k, v in enums.get("class_1070", {}).items()},
            "armor_materials": {k: {kk: vv for kk, vv in v.items() if kk != "ordinal"} for k, v in enums.get("class_1029", {}).items()},
            "armor_base_durability_by_slot": enums.get("armor_base_durability"),
            "enum_evidence": "(read) numbers decoded from the <clinit> bytecode stored in the BTW ASM-delta patch (class_1070 tool material, class_1029 armor material, class_1028 durability array); field meanings from the patched constructors",
            "items": items,
            "custom_block_items": bi,
            "registry_rows_not_extracted": missing,
        }
        data["meta"]["counts"] = {"registry_rows": len(reg_i), "item_records": len(items), "not_extracted": len(missing),
                                  "custom_block_items": len(bi), "other_assignments_skipped": skipped}
        (out / "items.json").write_text(dump(data))
        print("items: %d records, %d missing" % (len(items), len(missing)))


def dump(data):
    return json.dumps(data, indent=1, default=lambda o: {"unresolved": o.why} if isinstance(o, Unk) else str(o)) + "\n"


def meta(kind, source, reg):
    return {
        "kind": kind,
        "generated_by": "tools/extract_blocks_items.py",
        "source_version": "BTW CE 3.1.1 (CC BY 4.0), decompiled by tools/decompile_btw.sh",
        "source": source,
        "evidence": "(read) static reading of decompiled classes, no game run",
        "naming": "field names equal the BTW names in docs/features/registry-%s.tsv" % kind,
        "units": "hardness/resistance/light as BTW writes them (light_value is a 0.0-1.0 fraction); durability in uses",
        "note": "Vanilla methods keep Fabric intermediary names in 'unmapped_vanilla_calls'. Properties derived from "
                "intermediary names are (inferred), see mapping_assumptions. BTW's changes to vanilla blocks and vanilla "
                "items are not in this file (work package E8); only the tool and armor material tables, which BTW's own "
                "items use, were decoded from the patch.",
    }


def material_record(ex, idx, f, init, bci):
    if init is None:
        return {"name": f, "unresolved": "no initializer"}
    # chain of calls on `new class_NN(...)`
    n = init
    calls = []
    while n.type in ("parenthesized_expression", "cast_expression") or n.type == "method_invocation":
        if n.type == "method_invocation":
            a = n.child_by_field_name("arguments")
            calls.append((text(n.child_by_field_name("name"), bci.src), [jsonable(ex.ev.ev(x, {}, bci)) for x in (a.named_children if a is not None else [])]))
            n = n.child_by_field_name("object")
        else:
            n = n.named_children[-1] if n.type == "cast_expression" else n.named_children[0]
    calls.reverse()
    ty = text(n.child_by_field_name("type"), bci.src) if n.type == "object_creation_expression" else None
    a = n.child_by_field_name("arguments") if n.type == "object_creation_expression" else None
    args = [jsonable(ex.ev.ev(x, {}, bci)) for x in (a.named_children if a is not None else [])]
    return {"name": f, "class": ty, "ctor_args": args, "flag_calls": [{"m": c[0], "args": c[1]} for c in calls],
            "source": "btw.block.BTWBlocks"}


def sound_record(ex, idx, f, init, bci):
    if init is None:
        return {"name": f, "unresolved": "no initializer"}
    v = ex.ev.ev(init, {}, bci)
    if isinstance(v, dict) and "new" in v:
        rec = {"name": f, "class": v["new"], "args": jsonable(v.get("args"))}
    elif isinstance(v, dict) and "step_sound" in v:
        rec = {"name": f, "class": v["step_sound"], "args": jsonable(v["args"])}
        if v["step_sound"] == "ModStepSound" and len(v["args"]) >= 3:
            rec.update({"sound": v["args"][0], "volume": v["args"][1], "pitch": v["args"][2]})
    else:
        rec = {"name": f, "value": jsonable(v)}
    rec["source"] = "btw.block.BTWBlocks"
    return rec


def candle_records(ex, idx, bci, entries):
    ci = bci
    gen = find_method(ci, "genCandleBlock")
    if gen is None:
        return []
    # find the loop that fills coloredCandle and the id array
    m = find_method(ci, "instantiateModBlocks")
    src = text(m, ci.src)
    mm = re.search(r"coloredCandle\s*=\s*new\s+class_197\[(\d+)\]", src)
    ids = re.search(r"int\[\]\s+\w+\s*=\s*new int\[\]\s*\{([^}]*)\}", src)
    colours = None
    cc = idx.get("ColorHelper")
    recs = []
    n = int(mm.group(1)) if mm else 16
    idlist = [int(x) for x in re.findall(r"\d+", ids.group(1))] if ids else []
    # CandleBlock stats come from the class, not from per-colour calls
    cand = idx.get("CandleBlock")
    inst = Inst(cand)
    inst.class_name = "CandleBlock"
    for i in range(n):
        inst = Inst(cand)
        inst.class_name = "CandleBlock"
        co = [x for x in re.findall(r'"([A-Za-z]+)"', text(idx.get("ColorHelper").consts["colorOrder"], idx.get("ColorHelper").src))]
        cu = [x for x in re.findall(r'"([A-Za-z_]+)"', text(idx.get("ColorHelper").consts["colorOrderUnderscores"], idx.get("ColorHelper").src))]
        ex.ev.run_ctor(cand, [idlist[i] if i < len(idlist) else Unk("id"), i, "fcBlockCandle_" + co[i], "btw:" + cu[i] + "_candle"], inst, 0)
        inst.calls.append({"m": "hideFromEMI", "args": [], "via": None, "cond": False})
        inst.ctor_args = [idlist[i] if i < len(idlist) else None, i]
        r = block_record(ex, idx, "coloredCandle[%d]" % i, inst, "net.minecraft.class_197[]")
        r["colour_index"] = i
        recs.append(r)
    return recs


def block_items(ex, idx):
    ci = idx.get("BTWItems")
    m = find_method(ci, "registerCustomBlockItems")
    out = []
    if m is None:
        return out
    for st in m.child_by_field_name("body").named_children:
        if st.type != "expression_statement":
            continue
        e = st.named_children[0]
        if e.type != "assignment_expression":
            continue
        l = text(e.child_by_field_name("left"), ci.src)
        r = e.child_by_field_name("right")
        mm = re.search(r"BTWBlocks\.(\w+)\.field_466", l)
        if mm and r.type == "object_creation_expression":
            out.append({"block": mm.group(1), "item_class": text(r.child_by_field_name("type"), ci.src)})
    return out


if __name__ == "__main__":
    main()
