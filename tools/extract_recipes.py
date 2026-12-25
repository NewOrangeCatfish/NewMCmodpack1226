#!/usr/bin/env python3
"""Regenerate data/recipes/*.json from the decompiled BTW CE recipe lists in work/src.

Reads only work/src/crafting/recipe/*RecipeList.java (never committed). Contains a small Java-subset
interpreter: it runs the addRecipes() methods, expands for-loops and helper methods, and records every call
that adds a recipe. Facts only are written out (names, counts, numbers), in our own JSON format.

Usage: python3 -I tools/extract_recipes.py [work_dir] [out_dir]
"""
import collections, json, pathlib, re, sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
WORK = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else ROOT / "work"
OUT = pathlib.Path(sys.argv[2]) if len(sys.argv) > 2 else ROOT / "data" / "recipes"
RECIPE_DIR = WORK / "src" / "crafting" / "recipe"
PKG = "btw.crafting.recipe."

# ---------------------------------------------------------------- lexer
TOK = re.compile(r"""
  (?P<ws>\s+|//[^\n]*|/\*.*?\*/)
 |(?P<str>"(?:\\.|[^"\\])*")
 |(?P<chr>'(?:\\.|[^'\\])')
 |(?P<num>0[xX][0-9a-fA-F]+[lL]?|\d+\.\d*[fFdD]?|\.\d+[fFdD]?|\d+[fFdDlL]?)
 |(?P<id>[A-Za-z_$][A-Za-z_$0-9]*)
 |(?P<op>->|\+\+|--|<<=|>>=|>>>|<<|>>|<=|>=|==|!=|&&|\|\||\+=|-=|\*=|/=|\|=|&=|\^=|::|\.\.\.|[-+*/%<>=!&|^~?:;,.(){}\[\]@])
""", re.S | re.X)


class Tok:
    __slots__ = ("k", "v", "pos", "end")

    def __init__(self, k, v, pos, end):
        self.k, self.v, self.pos, self.end = k, v, pos, end

    def __repr__(self):
        return f"{self.k}:{self.v}"


def lex(src):
    out, i = [], 0
    while i < len(src):
        m = TOK.match(src, i)
        if not m:
            raise SyntaxError(f"lex error near {src[i:i+40]!r}")
        k = m.lastgroup
        if k != "ws":
            out.append(Tok(k, m.group(), i, m.end()))
        i = m.end()
    return out


class Char(str):
    pass


class JByte(int):
    """A value that the source cast to (byte); used to tell overloads apart."""


# ---------------------------------------------------------------- values
class Sym:
    """A named game object or an expression we cannot evaluate."""

    def __init__(self, ns, kind, name):
        self.ns, self.kind, self.name = ns, kind, name

    def ref(self):
        return f"{self.ns}:{self.name}" if self.ns else self.name

    def __repr__(self):
        return f"Sym({self.ns},{self.kind},{self.name})"


class Stack:
    def __init__(self, thing, count, meta):
        self.thing, self.count, self.meta = thing, count, meta


class TagRef:
    def __init__(self, name, count=None):
        self.name, self.count = name, count


class Lambda:
    def __init__(self, text):
        self.text = text


class Row:
    def __init__(self, system, data):
        self.system, self.data = system, data


class Unresolved(Exception):
    pass


def load_colors():
    f = WORK / "src-api" / "util" / "color" / "Color.java"
    out = {}
    if f.exists():
        for m in re.finditer(r"^\s+([A-Z_]+)\((\d+),\s*\d+\)", f.read_text(), re.M):
            out[m.group(1)] = int(m.group(2))
    return out


COLORS = load_colors()


def snake(name):
    s = re.sub(r"(?<=[a-z0-9])(?=[A-Z])", "_", name)
    return s.lower()


# ---------------------------------------------------------------- parser
class P:
    def __init__(self, toks, src):
        self.t, self.i, self.src = toks, 0, src

    def peek(self, o=0):
        j = self.i + o
        return self.t[j] if j < len(self.t) else Tok("eof", "", len(self.src), len(self.src))

    def nxt(self):
        t = self.peek()
        self.i += 1
        return t

    def is_(self, v, o=0):
        t = self.peek(o)
        return t.v == v and t.k in ("op", "id")

    def accept(self, v):
        if self.is_(v):
            self.i += 1
            return True
        return False

    def expect(self, v):
        t = self.nxt()
        if t.v != v:
            raise SyntaxError(f"expected {v} got {t.v} at {self.src[t.pos-60:t.pos+40]!r}")
        return t

    # ---- types
    def skip_type_args(self):
        if self.is_("<"):
            depth = 0
            while True:
                t = self.nxt()
                if t.v == "<":
                    depth += 1
                elif t.v == ">":
                    depth -= 1
                elif t.v == ">>":
                    depth -= 2
                if depth <= 0:
                    break

    def type_(self):
        t = self.nxt()
        name = t.v
        while self.is_(".") and self.peek(1).k == "id":
            self.nxt()
            name += "." + self.nxt().v
        self.skip_type_args()
        dims = 0
        while self.is_("[") and self.is_("]", 1):
            self.i += 2
            dims += 1
        return (name, dims)

    def looks_like_decl(self):
        """type ident ( = | ; | : | , )  with generics and arrays."""
        j = self.i
        t = self.t
        if j >= len(t) or t[j].k != "id":
            return False
        if t[j].v in ("return", "new", "if", "for", "while", "else", "throw", "this", "super", "switch", "do"):
            return False
        j += 1
        while j + 1 < len(t) and t[j].v == "." and t[j + 1].k == "id":
            j += 2
        if j < len(t) and t[j].v == "<":
            depth = 0
            while j < len(t):
                if t[j].v == "<":
                    depth += 1
                elif t[j].v == ">":
                    depth -= 1
                elif t[j].v == ">>":
                    depth -= 2
                j += 1
                if depth <= 0:
                    break
        while j + 1 < len(t) and t[j].v == "[" and t[j + 1].v == "]":
            j += 2
        return j + 1 < len(t) and t[j].k == "id" and t[j + 1].v in ("=", ";", ":", ",")

    # ---- statements
    def block(self):
        self.expect("{")
        out = []
        while not self.is_("}"):
            out.append(self.stmt())
        self.expect("}")
        return ("block", out)

    def stmt(self):
        t = self.peek()
        if self.is_("{"):
            return self.block()
        if self.is_(";"):
            self.nxt()
            return ("block", [])
        if t.v == "for" and t.k == "id":
            self.nxt()
            self.expect("(")
            if self.looks_like_decl() and self.peek(2).v == ":" or (self.looks_like_decl() and self._is_foreach()):
                typ = self.type_()
                var = self.nxt().v
                self.expect(":")
                it = self.expr()
                self.expect(")")
                return ("foreach", var, it, self.stmt())
            init = [] if self.is_(";") else [self.stmt_nosemi()]
            while self.accept(","):
                init.append(self.stmt_nosemi())
            self.expect(";")
            cond = None if self.is_(";") else self.expr()
            self.expect(";")
            upd = []
            while not self.is_(")"):
                upd.append(self.expr())
                self.accept(",")
            self.expect(")")
            return ("for", init, cond, upd, self.stmt())
        if t.v == "while" and t.k == "id":
            self.nxt()
            self.expect("(")
            c = self.expr()
            self.expect(")")
            return ("while", c, self.stmt())
        if t.v == "if" and t.k == "id":
            self.nxt()
            self.expect("(")
            c = self.expr()
            self.expect(")")
            a = self.stmt()
            b = None
            if self.accept("else"):
                b = self.stmt()
            return ("if", c, a, b)
        if t.v == "return" and t.k == "id":
            self.nxt()
            e = None if self.is_(";") else self.expr()
            self.expect(";")
            return ("return", e)
        if t.v in ("static",) and self.is_("{", 1):
            self.nxt()
            return self.block()
        s = self.stmt_nosemi()
        self.expect(";")
        return s

    def _is_foreach(self):
        j = self.i
        # scan to ':' before ';' at depth 0
        depth = 0
        while j < len(self.t):
            v = self.t[j].v
            if v in "([{":
                depth += 1
            elif v in ")]}":
                depth -= 1
                if depth < 0:
                    return False
            elif v == ";" and depth == 0:
                return False
            elif v == ":" and depth == 0:
                return True
            j += 1
        return False

    def stmt_nosemi(self):
        if self.peek().v == "final" and self.peek().k == "id":
            self.nxt()
        if self.looks_like_decl():
            typ = self.type_()
            decls = []
            while True:
                name = self.nxt().v
                dims = 0
                while self.is_("["):
                    self.i += 2
                    dims += 1
                init = None
                if self.accept("="):
                    init = self.array_init() if self.is_("{") else self.expr()
                decls.append((name, init))
                if not self.accept(","):
                    break
            return ("decl", typ, decls)
        return ("expr", self.expr())

    def array_init(self):
        self.expect("{")
        items = []
        while not self.is_("}"):
            items.append(self.array_init() if self.is_("{") else self.expr())
            if not self.accept(","):
                break
        self.expect("}")
        return ("array", items)

    # ---- expressions
    BIN = [
        ["||"], ["&&"], ["|"], ["^"], ["&"], ["==", "!="], ["<", ">", "<=", ">=", "instanceof"],
        ["<<", ">>", ">>>"], ["+", "-"], ["*", "/", "%"],
    ]

    def expr(self):
        lhs = self.ternary()
        if self.peek().k == "op" and self.peek().v in ("=", "+=", "-=", "*=", "/=", "|=", "&=", "^=", "<<=", ">>="):
            op = self.nxt().v
            rhs = self.expr()
            return ("assign", op, lhs, rhs)
        return lhs

    def ternary(self):
        c = self.binary(0)
        if self.accept("?"):
            a = self.expr()
            self.expect(":")
            b = self.ternary()
            return ("cond", c, a, b)
        return c

    def binary(self, lvl):
        if lvl >= len(self.BIN):
            return self.unary()
        lhs = self.binary(lvl + 1)
        while self.peek().v in self.BIN[lvl] and self.peek().k in ("op", "id"):
            op = self.nxt().v
            if op == "instanceof":
                self.type_()
                if self.peek().k == "id" and not self.is_(")") and self.peek().v not in ("&&", "||"):
                    self.nxt()  # pattern variable
                lhs = ("instanceof", lhs)
                continue
            rhs = self.binary(lvl + 1)
            lhs = ("bin", op, lhs, rhs)
        return lhs

    PRIMS = {"int", "byte", "short", "long", "float", "double", "char", "boolean"}

    def unary(self):
        t = self.peek()
        if t.k == "op" and t.v in ("!", "-", "+", "~"):
            self.nxt()
            return ("un", t.v, self.unary())
        if t.k == "op" and t.v in ("++", "--"):
            self.nxt()
            e = self.unary()
            return ("assign", "+=" if t.v == "++" else "-=", e, ("lit", 1))
        if t.v == "(" and t.k == "op":
            n = self.peek(1)
            # cast?
            if n.k == "id" and n.v in self.PRIMS and self.is_(")", 2):
                self.i += 3
                return ("cast", n.v, self.unary())
            if n.k == "id" and self._cast_ahead():
                j = self.i + 1
                self.i = j
                typ = self.type_()
                self.expect(")")
                return ("cast", typ[0], self.unary())
        return self.postfix()

    def _cast_ahead(self):
        j = self.i + 1
        t = self.t
        if t[j].k != "id":
            return False
        j += 1
        while j + 1 < len(t) and t[j].v == "." and t[j + 1].k == "id":
            j += 2
        if j < len(t) and t[j].v == "<":
            depth = 0
            while j < len(t):
                if t[j].v == "<":
                    depth += 1
                elif t[j].v == ">":
                    depth -= 1
                elif t[j].v == ">>":
                    depth -= 2
                j += 1
                if depth <= 0:
                    break
        if j >= len(t) or t[j].v != ")":
            return False
        n = t[j + 1] if j + 1 < len(t) else None
        if n is None:
            return False
        # a type name starts with an upper-case letter in this code base
        return (n.k in ("id", "str", "num", "chr") or n.v in ("(", "!", "~")) and t[self.i + 1].v[0].isupper() and n.v not in ("instanceof",)

    def postfix(self):
        e = self.primary()
        while True:
            if self.is_("."):
                self.nxt()
                if self.is_("<"):
                    self.skip_type_args()
                name = self.nxt().v
                if self.is_("("):
                    npos = self.t[self.i - 1].pos
                    e = ("call", e, name, self.args(), npos)
                else:
                    e = ("field", e, name)
            elif self.is_("["):
                self.nxt()
                ix = self.expr()
                self.expect("]")
                e = ("index", e, ix)
            elif self.is_("::"):
                self.nxt()
                self.nxt()
                e = ("lit", None)
            elif self.peek().v in ("++", "--") and self.peek().k == "op":
                op = self.nxt().v
                e = ("postinc", e, 1 if op == "++" else -1)
            else:
                return e

    def args(self):
        self.expect("(")
        out = []
        while not self.is_(")"):
            out.append(self.expr())
            if not self.accept(","):
                break
        self.expect(")")
        return out

    def primary(self):
        t = self.nxt()
        if t.k == "num":
            v = t.v.rstrip("fFdDlL") if not t.v.lower().startswith("0x") else t.v.rstrip("lL")
            if v.lower().startswith("0x"):
                return ("lit", int(v, 16))
            return ("lit", float(v) if ("." in v or t.v[-1] in "fFdD") else int(v))
        if t.k == "str":
            return ("lit", bytes(t.v[1:-1], "utf-8").decode("unicode_escape"))
        if t.k == "chr":
            return ("lit", Char(bytes(t.v[1:-1], "utf-8").decode("unicode_escape")))
        if t.v == "(" and t.k == "op":
            # lambda with parens?
            j, depth = self.i, 1
            while depth:
                if self.t[j].v == "(":
                    depth += 1
                elif self.t[j].v == ")":
                    depth -= 1
                j += 1
            if self.t[j].v == "->":
                start = t.pos
                self.i = j + 1
                return self.lambda_body(start)
            e = self.expr()
            self.expect(")")
            return ("paren", e)
        if t.k == "id":
            if t.v in ("true", "false"):
                return ("lit", t.v == "true")
            if t.v == "null":
                return ("lit", None)
            if t.v == "new":
                return self.new_()
            if self.is_("->"):
                self.nxt()
                return self.lambda_body(t.pos)
            if self.is_("("):
                return ("call", None, t.v, self.args(), t.pos)
            return ("name", t.v)
        raise SyntaxError(f"unexpected token {t.v!r} near {self.src[t.pos-60:t.pos+60]!r}")

    def lambda_body(self, start):
        if self.is_("{"):
            self.block()
        else:
            self.expr()
        end = self.t[self.i - 1].end
        return ("lambda", self.src[start:end])

    def new_(self):
        typ = self.type_no_dims()
        if self.is_("["):
            dims = 0
            sizes = []
            while self.is_("["):
                self.nxt()
                if self.is_("]"):
                    self.nxt()
                else:
                    sizes.append(self.expr())
                    self.expect("]")
                dims += 1
            if self.is_("{"):
                return self.array_init()
            return ("newarray", typ, sizes)
        a = self.args()
        if self.is_("{"):  # anonymous class body: skip
            depth = 0
            while True:
                t = self.nxt()
                if t.v == "{":
                    depth += 1
                elif t.v == "}":
                    depth -= 1
                    if depth == 0:
                        break
        return ("new", typ, a)

    def type_no_dims(self):
        name = self.nxt().v
        while self.is_(".") and self.peek(1).k == "id":
            self.nxt()
            name += "." + self.nxt().v
        self.skip_type_args()
        return name


def parse_class(path):
    src = path.read_text(encoding="utf-8")
    toks = lex(src)
    p = P(toks, src)
    methods = {}
    statics = []  # static init blocks and field inits (name, expr)
    # skip to class body
    while not (p.peek().v == "class" and p.peek().k == "id"):
        p.nxt()
    p.nxt()
    cname = p.nxt().v
    while not p.is_("{"):
        p.nxt()
    p.expect("{")
    while not p.is_("}"):
        mods = set()
        while p.peek().k == "id" and p.peek().v in ("public", "private", "protected", "static", "final", "abstract", "synchronized"):
            mods.add(p.nxt().v)
        if p.is_("{"):
            statics.append(("block", p.block()))
            continue
        if p.is_("@"):
            p.nxt(); p.nxt()
            continue
        # type
        if p.peek().k == "id" and p.is_("(", 1):
            # constructor
            p.nxt(); p.args_decl() if hasattr(p, "args_decl") else skip_parens(p)
            skip_block(p)
            continue
        typ = p.type_()
        name = p.nxt().v
        if p.is_("("):
            params = parse_params(p)
            if p.accept("throws"):
                p.type_()
            if p.is_("{"):
                body = p.block()
            else:
                p.expect(";")
                body = None
            methods.setdefault(name, []).append((params, body, "static" in mods))
        else:
            init = None
            dims = 0
            while p.is_("["):
                p.i += 2
            if p.accept("="):
                init = p.array_init() if p.is_("{") else p.expr()
            p.expect(";")
            if "static" in mods and init is not None:
                statics.append(("field", name, init))
    return cname, methods, statics, src


def skip_parens(p):
    p.expect("(")
    depth = 1
    while depth:
        t = p.nxt()
        if t.v == "(":
            depth += 1
        elif t.v == ")":
            depth -= 1


def skip_block(p):
    p.expect("{")
    depth = 1
    while depth:
        t = p.nxt()
        if t.v == "{":
            depth += 1
        elif t.v == "}":
            depth -= 1


def parse_params(p):
    p.expect("(")
    params = []
    while not p.is_(")"):
        if p.peek().v == "final":
            p.nxt()
        typ = p.type_()
        if p.accept("..."):
            typ = (typ[0], typ[1] + 1)
        name = p.nxt().v
        params.append((typ, name))
        if not p.accept(","):
            break
    p.expect(")")
    return params


# ---------------------------------------------------------------- interpreter
STATE = {"unresolved": collections.Counter(), "trace": []}


class Return(Exception):
    def __init__(self, v):
        self.v = v


class Interp:
    def __init__(self, classes):
        self.classes = classes  # name -> (methods, statics, env)
        self.rows = []
        self.removed = []
        self.cur_method = ""
        self.cur_class = ""
        self.site = None
        self.pending_site = None
        self.loops = []
        self.warnings = collections.Counter()

    # ---- name resolution for game objects
    def resolve_name(self, base, name):
        if base == "BTWItems":
            return Sym("btw", "item", name)
        if base == "BTWBlocks":
            return Sym("btw", "block", name)
        if base == "BTWTags":
            return TagRef(name)
        if base == "Item":
            return Sym("vanilla", "item", name.lower())
        if base == "Block":
            return Sym("vanilla", "block", name.lower())
        return None

    def ev(self, e, env):
        k = e[0]
        if k == "lit":
            return e[1]
        if k == "paren":
            return self.ev(e[1], env)
        if k == "name":
            n = e[1]
            if n in env:
                return env[n]
            c = self.classes.get(self.cur_class)
            if c and n in c["fields"]:
                return c["fields"][n]
            return Sym(None, "class", n)  # class name or unknown
        if k == "field":
            base = self.ev(e[1], env)
            return self.field(base, e[2], e)
        if k == "index":
            b = self.ev(e[1], env)
            ix = self.ev(e[2], env)
            if isinstance(b, list) and isinstance(ix, int) and 0 <= ix < len(b):
                return b[ix]
            if isinstance(b, Sym) and b.kind == "class" and b.name == "Item":
                return ix  # Item.ITEMS[id] -> keep id marker
            if isinstance(ix, (Sym,)):
                return Sym(ix.ns, "item", ix.name)
            return self.opaque(e, env)
        if k == "array":
            return [self.ev(x, env) if x[0] != "array" else self.ev(x, env) for x in e[1]]
        if k == "newarray":
            return []
        if k == "new":
            return self.new(e, env)
        if k == "call":
            return self.call(e, env)
        if k == "un":
            v = self.ev(e[2], env)
            if not isinstance(v, (int, float, bool)):
                return self.opaque(e, env)
            return {"!": lambda x: not x, "-": lambda x: -x, "+": lambda x: +x, "~": lambda x: ~int(x)}[e[1]](v)
        if k == "bin":
            return self.binop(e, env)
        if k == "cast":
            v = self.ev(e[2], env)
            if e[1] == "byte" and isinstance(v, (int, float)):
                return JByte(int(v))
            if e[1] in ("int", "short", "long") and isinstance(v, (int, float)):
                return int(v)
            return v
        if k == "cond":
            c = self.ev(e[1], env)
            if isinstance(c, bool):
                return self.ev(e[2] if c else e[3], env)
            return self.opaque(e, env)
        if k == "lambda":
            return Lambda(e[1])
        if k == "assign":
            return self.assign(e, env)
        if k == "postinc":
            old = self.ev(e[1], env)
            self.assign(("assign", "+=", e[1], ("lit", e[2])), env)
            return old
        if k == "instanceof":
            return False
        raise Unresolved(f"expr kind {k}")

    def opaque(self, e, env):
        return Sym(None, "expr", self.render(e, env))

    def render(self, e, env):
        k = e[0]
        if k == "lit":
            return json.dumps(e[1]) if isinstance(e[1], str) else str(e[1])
        if k == "name":
            v = env.get(e[1], None) if e[1] in env else None
            return str(v) if isinstance(v, (int, float)) and not isinstance(v, bool) else e[1]
        if k == "field":
            return self.render(e[1], env) + "." + e[2]
        if k == "call":
            base = (self.render(e[1], env) + ".") if e[1] else ""
            return base + e[2] + "(" + ", ".join(self.render(a, env) for a in e[3]) + ")"
        if k == "bin":
            return f"({self.render(e[2], env)} {e[1]} {self.render(e[3], env)})"
        if k == "un":
            return e[1] + self.render(e[2], env)
        if k == "paren":
            return "(" + self.render(e[1], env) + ")"
        if k == "cast":
            return self.render(e[2], env)
        if k == "index":
            return self.render(e[1], env) + "[" + self.render(e[2], env) + "]"
        if k == "cond":
            return f"({self.render(e[1], env)} ? {self.render(e[2], env)} : {self.render(e[3], env)})"
        return f"<{k}>"

    def field(self, base, name, e):
        if isinstance(base, Sym) and base.kind == "class" and name == "class":
            return Sym(None, "classref", base.name)
        if isinstance(base, Sym) and base.kind == "class":
            r = self.resolve_name(base.name, name)
            if r is not None:
                return r
            c = self.classes.get(base.name)
            if c and name in c["fields"]:
                return c["fields"][name]
            # Color.RED etc, or Class.FIELD
            return Sym(None, "const", f"{base.name}.{name}")
        if isinstance(base, Sym) and base.kind == "const" and name == "colorID":
            cn = base.name.split(".")[-1]
            if base.name.startswith("Color.") and cn in COLORS:
                return COLORS[cn]
            return Sym(None, "const", f"{base.name}.{name}")
        if isinstance(base, (Sym,)) and name in ("id", "blockID", "itemID"):
            return base
        if isinstance(base, list) and name == "length":
            return len(base)
        if isinstance(base, Sym):
            return Sym(None, "expr", f"{base.ref() if base.ns else base.name}.{name}")
        return Sym(None, "expr", f"?.{name}")

    def binop(self, e, env):
        op = e[1]
        a = self.ev(e[2], env)
        if op == "&&" and a is False:
            return False
        if op == "||" and a is True:
            return True
        b = self.ev(e[3], env)
        nums = (int, float, bool)
        if isinstance(a, nums) and isinstance(b, nums):
            if op == "/" and isinstance(a, int) and isinstance(b, int):
                return int(a / b)
            try:
                return {
                    "+": lambda: a + b, "-": lambda: a - b, "*": lambda: a * b, "%": lambda: a % b,
                    "<": lambda: a < b, ">": lambda: a > b, "<=": lambda: a <= b, ">=": lambda: a >= b,
                    "==": lambda: a == b, "!=": lambda: a != b, "&&": lambda: bool(a and b), "||": lambda: bool(a or b),
                    "<<": lambda: int(a) << int(b), ">>": lambda: int(a) >> int(b), ">>>": lambda: int(a) >> int(b),
                    "|": lambda: int(a) | int(b), "&": lambda: int(a) & int(b), "^": lambda: int(a) ^ int(b),
                }[op]()
            except KeyError:
                pass
        if op == "+" and isinstance(a, str) and isinstance(b, (str, int)):
            return a + str(b)
        return self.opaque(e, env)

    def assign(self, e, env):
        _, op, lhs, rhs = e
        v = self.ev(rhs, env)
        if lhs[0] == "name":
            if op != "=":
                cur = env.get(lhs[1])
                if isinstance(cur, (int, float)) and isinstance(v, (int, float)):
                    v = {"+=": cur + v, "-=": cur - v, "*=": cur * v}.get(op, cur)
            env[lhs[1]] = v
        elif lhs[0] == "index":
            arr = self.ev(lhs[1], env)
            ix = self.ev(lhs[2], env)
            if isinstance(arr, list) and isinstance(ix, int):
                while len(arr) <= ix:
                    arr.append(None)
                arr[ix] = v
        return v

    # ---- object construction
    def new(self, e, env):
        typ = e[1].split(".")[-1]
        args = [self.ev(a, env) for a in e[2]]
        if typ == "ItemStack":
            return self.make_stack(args, e)
        if typ == "ConditionalRecipe":
            r = args[0]
            if isinstance(r, Row):
                cond = args[1].text if len(args) > 1 and isinstance(args[1], Lambda) else None
                r.data["condition"] = condition_of(cond)
            return r
        if typ in ("ArrayList", "HashMap", "HashSet", "Identifier"):
            return []
        if typ in ("FishingRodBaitingRecipe", "KnittingRecipe", "WoolArmorRecipe", "WoolBlockRecipe"):
            return Sym(None, "customclass", typ)
        return Sym(None, "expr", f"new {typ}(...)")

    def make_stack(self, args, e):
        if not args:
            return Sym(None, "expr", "ItemStack()")
        thing = args[0]
        count = args[1] if len(args) > 1 else 1
        meta = args[2] if len(args) > 2 else None
        if isinstance(thing, int):
            thing = Sym(None, "item", f"id#{thing}")
        return Stack(thing, count, meta)

    # ---- calls
    def call(self, e, env):
        _, recv, name, argx, cpos = e
        self.pending_site = (self.cur_class, cpos)
        # receiver chain evaluation
        if recv is None:
            return self.call_local(name, argx, env)
        # TagInstance.of
        if recv == ("name", "TagInstance") and name == "of":
            a = [self.ev(x, env) for x in argx]
            t = a[0]
            if isinstance(t, TagRef):
                return TagRef(t.name, a[1] if len(a) > 1 else None)
            return TagRef(str(getattr(t, "name", t)), a[1] if len(a) > 1 else None)
        if recv == ("name", "RecipeManager"):
            args = [self.ev(x, env) for x in argx]
            self.site = (self.cur_class, cpos)
            return self.recipe_manager(name, args, env)
        if recv[0] == "name" and (recv[1], name) in KNOWN_STATIC:
            args = [self.ev(x, env) for x in argx]
            if all(isinstance(a, int) for a in args):
                return KNOWN_STATIC[(recv[1], name)](*args)
        # static helper in a known class, e.g. CraftingRecipeList.addSubBlockRecipesOfType
        if recv[0] == "name" and recv[1] in self.classes and name in self.classes[recv[1]]["methods"]:
            args = [self.ev(x, env) for x in argx]
            return self.invoke(recv[1], name, args)
        rv = self.ev(recv, env)
        args = [self.ev(x, env) for x in argx]
        self.site = (self.cur_class, cpos)
        return self.method_on(rv, name, args, e, env)

    def call_local(self, name, argx, env):
        args = [self.ev(x, env) for x in argx]
        c = self.classes.get(self.cur_class)
        if c and name in c["methods"]:
            return self.invoke(self.cur_class, name, args)
        if name in ("loc",):
            return Sym(None, "expr", "id")
        return Sym(None, "expr", f"{name}(...)")

    def invoke(self, cls, name, args):
        c = self.classes[cls]
        cands = [m for m in c["methods"][name] if len(m[0]) == len(args)]
        if not cands:
            raise Unresolved(f"no overload {cls}.{name}/{len(args)}")
        params, body, _ = cands[0]
        if len(cands) > 1:
            cands.sort(key=lambda m: -sum(1 for (ty, _), a in zip(m[0], args) if arg_fits(ty, a)))
            params, body, _ = cands[0]
        env = {pn: a for (pt, pn), a in zip(params, args)}
        saved = (self.cur_class, self.cur_method)
        self.cur_class = cls
        if name not in ("addRecipes",) or True:
            self.cur_method = name
        try:
            self.run(body, env)
        except Return as r:
            return r.v
        finally:
            self.cur_class, self.cur_method = saved
        return None

    def method_on(self, rv, name, args, e, env):
        # chain markers on rows
        if isinstance(rv, Row):
            d = rv.data
            if name == "setAsDefaultAfterAchievement":
                d["unlock"] = {"default_after_achievement": ach(args[0])}
            elif name == "setAsDefaultUntilAchievement":
                d["unlock"] = {"default_until_achievement": ach(args[0])}
            elif name == "hideFromEMI":
                d["hidden_in_recipe_viewer"] = True
            elif name == "setVisualOutputStack":
                d["visual_output"] = stack_json(args[0])
            elif name == "setEffect":
                d["effect"] = args[0].name if isinstance(args[0], Sym) else "custom"
            return rv
        base_text = self.render(e[1], env) if e[1] else ""
        # managers
        mgr = re.match(r"(\w*CraftingManager)\.(getInstance\(\)|instance)$", base_text)
        if mgr and name in ("addRecipe", "addShapelessRecipe", "addSoulRecipe"):
            return self.manager_add(mgr.group(1), name, args)
        if base_text == "SmeltingRecipeRegistry.getInstance()" and name in ("addSmelting", "method_3488"):
            return self.add_smelting(args)
        if base_text.startswith("SmeltingRecipeRegistry.getInstance().getRecipeMap()") and name == "remove":
            self.removed.append(("smelting", ing_json(args[0]), self.cur_class, self.cur_method, self.site))
            return None
        if base_text == "RecipeDispatcher.getInstance()" and name in ("createRecipe", "createShapelessRecipe"):
            return self.make_grid(name == "createShapelessRecipe", args, self.src())
        if name == "add" and base_text.endswith("getAllRecipes()"):
            if args and isinstance(args[0], Row):
                args[0].site = self.site
                self.rows.append(args[0])
            elif args and isinstance(args[0], Sym) and args[0].kind == "customclass":
                r = Row("custom_crafting", {"system": "custom_crafting", "class": args[0].name, "source": PKG + self.cur_class + "." + self.cur_method})
                r.site = self.site
                self.rows.append(r)
            return None
        if isinstance(rv, list) and name == "add":
            rv.append(args[0] if args else None)
            return None
        if isinstance(rv, list) and name == "size":
            return len(rv)
        if isinstance(rv, list) and name == "get" and isinstance(args[0], int) and args[0] < len(rv):
            return rv[args[0]]
        if isinstance(rv, Sym) and name in ("getIsCorner", "isDecorative", "getItemDamageForType"):
            return Sym(None, "expr", f"{base_text}.{name}({', '.join(str(a) for a in args)})")
        return Sym(None, "expr", self.render(e, env))

    # ---- row builders
    def src(self):
        return PKG + self.cur_class + "." + self.cur_method

    def add_row(self, system, data):
        data = {"system": system, **data}
        data.setdefault("source", self.src())
        r = Row(system, data)
        r.site = self.site
        self.rows.append(r)
        return r

    def recipe_manager(self, name, args, env):
        m = getattr(self, "rm_" + name, None)
        if m:
            return m(args)
        self.warnings[f"RecipeManager.{name}"] += 1
        return Sym(None, "expr", f"RecipeManager.{name}(...)")

    def rm_addRecipe(self, a):
        return self.make_grid(False, a, self.src(), add=True)

    def rm_addShapelessRecipe(self, a):
        return self.make_grid(True, a, self.src(), add=True)

    def rm_addShapelessRecipeWithSecondaryOutputIndicator(self, a):
        if len(a) == 3:
            r = self.make_grid(True, [a[0], a[2]], self.src(), add=True)
            r.data["secondary_output_indicator"] = [stack_json(x) for x in (a[1] if isinstance(a[1], list) else [a[1]])]
            return r

    def rm_addShapedRecipeWithCustomClass(self, a):
        r = self.make_grid(False, a[1:], self.src(), add=True)
        r.data["custom_class"] = a[0].name.split(".")[-1] if isinstance(a[0], Sym) else str(a[0])
        return r

    def rm_removeVanillaRecipe(self, a):
        r = self.make_grid(False, a, self.src(), add=False)
        self.removed.append(("shaped_crafting", r.data, self.cur_class, self.cur_method, self.site))

    def rm_removeVanillaShapelessRecipe(self, a):
        r = self.make_grid(True, a, self.src(), add=False)
        self.removed.append(("shapeless_crafting", r.data, self.cur_class, self.cur_method, self.site))

    def rm_removeSoulforgeRecipe(self, a):
        r = self.make_grid(False, a, self.src(), add=False)
        self.removed.append(("soulforge", r.data, self.cur_class, self.cur_method, self.site))

    def rm_removeShapelessSoulforgeRecipe(self, a):
        r = self.make_grid(True, a, self.src(), add=False)
        self.removed.append(("soulforge", r.data, self.cur_class, self.cur_method, self.site))

    def rm_addSoulforgeRecipe(self, a):
        return self.make_grid(False, a, self.src(), add=True, system="soulforge")

    def rm_addShapelessSoulforgeRecipe(self, a):
        return self.make_grid(True, a, self.src(), add=True, system="soulforge")

    def make_grid(self, shapeless, a, src, add=False, system=None):
        out = a[0]
        items = a[1] if len(a) > 1 else []
        data = {"output": stack_json(out)}
        if shapeless:
            data["shape"] = "shapeless"
            data["inputs"] = [ing_json(x) for x in items]
        else:
            pat, key, i = [], {}, 0
            while i < len(items) and isinstance(items[i], str) and not isinstance(items[i], Char):
                pat.append(items[i])
                i += 1
            while i + 1 < len(items):
                key[str(items[i])] = ing_json(items[i + 1])
                i += 2
            data["shape"] = "shaped"
            data["pattern"] = pat
            data["key"] = key
        sysname = system or ("shapeless_crafting" if shapeless else "shaped_crafting")
        if add:
            return self.add_row(sysname, data)
        d = {"system": sysname, **data, "source": src}
        return Row(sysname, d)

    def make_grid_cond(self, shapeless, a, src):
        return self.make_grid(shapeless, a, src)

    def rm_addCauldronRecipe(self, a):
        return self.bulk("cauldron", a)

    def rm_addStokedCauldronRecipe(self, a):
        return self.bulk("stoked_cauldron", a)

    def rm_addCrucibleRecipe(self, a):
        return self.bulk("crucible", a)

    def rm_addStokedCrucibleRecipe(self, a):
        return self.bulk("stoked_crucible", a)

    def rm_addMillStoneRecipe(self, a):
        return self.bulk("millstone", a)

    def bulk(self, system, a):
        outs = a[0] if isinstance(a[0], list) else [a[0]]
        ins = a[1] if isinstance(a[1], list) else [a[1]]
        return self.add_row(system, {"inputs": [ing_json(x) for x in ins], "outputs": [stack_json(x) for x in outs]})

    def manager_add(self, mgr, name, a):
        table = {
            "CauldronCraftingManager": "cauldron", "CauldronStokedCraftingManager": "stoked_cauldron",
            "CrucibleCraftingManager": "crucible", "CrucibleStokedCraftingManager": "stoked_crucible",
            "MillStoneCraftingManager": "millstone",
        }
        if mgr in table:
            return self.bulk(table[mgr], a)
        self.warnings[f"{mgr}.{name}"] += 1
        return None

    def rm_addCampfireRecipe(self, a):
        return self.add_row("campfire", {"inputs": [ing_json(a[0])], "outputs": [stack_json(a[1])]})

    def add_smelting(self, a):
        d = {"inputs": [ing_json(a[0])], "outputs": [stack_json(a[1])], "xp": a[2]}
        if len(a) > 3:
            d["extra_int"] = a[3]
        return self.add_row("smelting", d)

    def rm_addKilnRecipe(self, a):
        # overloads: (out, block [, int meta | int[] metas] [, byte multiplier]); a (byte) cast marks the multiplier
        outs = a[0] if isinstance(a[0], list) else [a[0]]
        metas, mult = [32767], 1
        for x in a[2:]:
            if isinstance(x, JByte):
                mult = int(x)
            elif isinstance(x, list):
                metas = x
            elif isinstance(x, int):
                metas = [x]
        return self.add_row("kiln", {"input_block": thing_json(a[1]), "metas": metas, "outputs": [stack_json(x) for x in outs], "cook_time_multiplier": mult})

    def rm_addSawRecipe(self, a):
        outs = a[0] if isinstance(a[0], list) else [a[0]]
        metas = [32767]
        if len(a) > 2:
            metas = a[2] if isinstance(a[2], list) else [a[2]]
        return self.add_row("saw", {"input_block": thing_json(a[1]), "metas": metas, "outputs": [stack_json(x) for x in outs]})

    def rm_addSubBlockRecipesToSaw(self, a):
        base, bmeta, siding, moulding = a[0], a[1], a[2], a[3]
        gear = Sym("btw", "item", "gear")
        f = self.classes["RecipeManager"]["fields"]
        sm, mm, cm = f["sidingMetas"], f["mouldingMetas"], f["cornerMetas"]
        if len(a) >= 8:
            sid, mid, cid, im = a[4], a[5], a[6], a[7]
            outs = [
                (Stack(Sym("btw", "item", item_stub(sid)), 2, im), base, [bmeta]),
                (Stack(Sym("btw", "item", item_stub(mid)), 2, im), siding, sm),
                (Stack(Sym("btw", "item", item_stub(cid)), 2, im), moulding, mm),
                (Stack(gear, 2, None), siding, cm),
                (Stack(Sym("btw", "item", item_stub(cid)), 2, im), siding, [14]),
            ]
            unlock = {"default_after_achievement": "CRAFT_SAW"}
        else:
            outs = [
                (Stack(siding, 2, 0), base, [bmeta]),
                (Stack(moulding, 2, 0), siding, sm),
                (Stack(siding, 2, 1), moulding, mm),
                (Stack(gear, 2, 0), siding, cm),
                (Stack(siding, 2, 1), siding, [14]),
            ]
            unlock = None
        for s, blk, metas in outs:
            d = {"input_block": thing_json(blk), "metas": metas if isinstance(metas, list) else [metas],
                 "outputs": [stack_json(s)], "helper": "addSubBlockRecipesToSaw"}
            if unlock:
                d["unlock"] = unlock
            self.add_row("saw", d)

    def rm_addPistonPackingRecipe(self, a):
        # (Block out, [int meta], [secondary], input | inputs)
        out = a[0]
        meta, sec, ins = 0, None, None
        rest = a[1:]
        for x in rest:
            if isinstance(x, int) and ins is None and sec is None and not isinstance(x, bool):
                meta = x
            elif isinstance(x, Stack) and not (x is rest[-1]):
                sec = [x]
            elif isinstance(x, list) and x is not rest[-1]:
                sec = x
            else:
                ins = x
        if ins is None:
            ins = rest[-1]
        ins = ins if isinstance(ins, list) else [ins]
        d = {"inputs": [ing_json(x) for x in ins], "output": {"block": thing_json(out), "meta": meta}}
        if sec:
            d["secondary_outputs"] = [stack_json(x) for x in sec]
        return self.add_row("piston_packing", d)

    def rm_addLoomRecipe(self, a):
        outs = a[0] if isinstance(a[0], list) else [a[0]]
        ins = a[1:]
        if len(ins) == 1 and isinstance(ins[0], list):
            ins = ins[0]
        return self.add_row("loom", {"inputs": [ing_json(x) for x in ins], "outputs": [stack_json(x) for x in outs]})

    def rm_addHopperFilteringRecipe(self, a):
        if len(a) == 3:
            hop, fil, inp, flt = a[0], None, a[1], a[2]
        else:
            hop, fil, inp, flt = a
        d = {"input": ing_json(inp), "filter": ing_json(flt), "hopper_output": stack_json(hop)}
        if fil is not None:
            d["filtered_output"] = stack_json(fil)
        return self.add_row("hopper_filtering", d)

    def rm_addHopperSoulRecipe(self, a):
        return self.add_row("hopper_filtering", {"input": ing_json(a[1]), "filter": {"block": "vanilla:soulsand"}, "filtered_output": stack_json(a[0]), "soul_recipe": True})

    def rm_addTurntableRecipe(self, a):
        # (Block out, [int outMeta], [ItemStack[] ejected], Block input, [int|int[] metas], int rotations)
        i = 0
        out = a[i]; i += 1
        out_meta = 0
        if isinstance(a[i], int) and not isinstance(a[i], bool) and isinstance(a[i + 1], (list, Sym)) or (isinstance(a[i], int) and len(a) >= 5):
            out_meta = a[i]; i += 1
        ejected = None
        if isinstance(a[i], list) and (not a[i] or isinstance(a[i][0], Stack)):
            ejected = a[i]; i += 1
        elif a[i] is None:
            i += 1
        blk = a[i]; i += 1
        metas = [32767]
        if i < len(a) - 1:
            metas = a[i] if isinstance(a[i], list) else [a[i]]
            i += 1
        rot = a[i]
        d = {"input_block": thing_json(blk), "metas": metas, "output_block": thing_json(out) if out is not None else None, "output_meta": out_meta, "rotations": rot}
        if ejected:
            d["ejected_items"] = [stack_json(x) for x in ejected]
        return self.add_row("turntable", d)

    def rm_addLogChoppingRecipe(self, a):
        if len(a) == 3:
            d = {"output": stack_json(a[0]), "secondary_outputs": [stack_json(x) for x in (a[1] or [])], "input": ing_json(a[2])}
        else:
            d = {"output": stack_json(a[0]), "secondary_outputs": [stack_json(x) for x in (a[1] or [])],
                 "output_low_quality": stack_json(a[2]), "secondary_outputs_low_quality": [stack_json(x) for x in (a[3] or [])], "input": ing_json(a[4])}
        return self.add_row("log_chopping", d)

    # ---- statements
    def run(self, s, env):
        k = s[0]
        if k == "block":
            for x in s[1]:
                self.run(x, env)
        elif k == "decl":
            for name, init in s[2]:
                env[name] = None if init is None else self.ev(init, env)
        elif k == "expr":
            self.ev(s[1], env)
        elif k == "if":
            c = self.ev(s[1], env)
            if c is True or (c not in (False, None) and not isinstance(c, (Sym,))):
                self.run(s[2], env)
            elif c is False or c is None:
                if s[3]:
                    self.run(s[3], env)
            else:
                # undecidable condition: run neither, remember
                self.warnings[f"undecided if in {self.cur_class}.{self.cur_method}"] += 1
        elif k == "for":
            for i in s[1]:
                self.run(i, env)
            guard = 0
            loop_rec = {"where": f"{self.cur_class}.{self.cur_method}", "trips": 0}
            self.loops.append(loop_rec)
            while True:
                c = self.ev(s[2], env) if s[2] else True
                if not isinstance(c, bool):
                    raise Unresolved(f"loop condition not resolvable in {self.cur_class}.{self.cur_method}")
                if not c:
                    break
                self.run(s[4], env)
                for u in s[3]:
                    self.ev(u, env)
                guard += 1
                loop_rec["trips"] = guard
                if guard > 10000:
                    raise Unresolved("runaway loop")
        elif k == "return":
            raise Return(None if s[1] is None else self.ev(s[1], env))
        elif k == "foreach" or k == "while":
            raise Unresolved(f"{k} not supported")


# Small pure functions of the game code that recipe lists call with plain integers.
# WoolBlock.method_5541 is vanilla's dye-to-wool colour flip (~x & 15): (inferred) from vanilla; the same flip is
# visible in LoomRecipeList (15 - i). getItemDamageForType: (read) WoodMoulding/SidingDecorativeStubBlockItem.
KNOWN_STATIC = {
    ("WoolBlock", "method_5541"): lambda x: ~x & 15,
    ("WoodMouldingDecorativeStubBlockItem", "getItemDamageForType"): lambda t, b: t & 3 | t >> 2 << 4 | b << 2,
    ("WoodSidingDecorativeStubBlockItem", "getItemDamageForType"): lambda t, b: t & 3 | t >> 2 << 4 | b << 2,
}


def arg_fits(ty, a):
    t, dims = ty
    if dims:
        return isinstance(a, list)
    if t in ("int", "byte", "short", "long"):
        return isinstance(a, int) and not isinstance(a, bool)
    if t == "boolean":
        return isinstance(a, bool)
    if t == "ItemStack":
        return isinstance(a, Stack)
    return True


def item_stub(s):
    n = s.name if isinstance(s, Sym) else str(s)
    return n.replace("StubID", "Stub")


def ach(x):
    return x.name.split(".")[-1] if isinstance(x, Sym) else str(x)


def condition_of(text):
    if not text:
        return None
    m = re.search(r"(\w+)\.class", text)
    neg = text.split("->", 1)[1].strip().startswith("!") if "->" in text else False
    if m:
        return {"difficulty_parameter": m.group(1), "must_be": not neg}
    return {"lambda": "unparsed"}


def thing_json(t):
    if t is None:
        return None
    if isinstance(t, Sym):
        if t.kind in ("item", "block"):
            return t.ref()
        return t.ref() if t.ns else t.name
    if isinstance(t, Stack):
        return thing_json(t.thing)
    if isinstance(t, int):
        return f"id#{t}"
    return str(t)


def meta_json(m):
    if m is None or isinstance(m, int):
        return m
    if isinstance(m, Sym):
        return {"expr": m.name if m.kind == "expr" else m.name}
    return str(m)


def count_json(c):
    return c if isinstance(c, int) else (c.name if isinstance(c, Sym) else str(c))


def kind_of(t):
    return t.kind if isinstance(t, Sym) and t.kind in ("item", "block") else "item"


def stack_json(s):
    if s is None:
        return None
    if isinstance(s, list):
        return [stack_json(x) for x in s]
    if isinstance(s, Stack):
        d = {kind_of(s.thing): thing_json(s.thing), "count": count_json(s.count)}
        if s.meta is not None:
            d["meta"] = meta_json(s.meta)
        return d
    return ing_json(s)


def ing_json(x):
    if isinstance(x, Stack):
        return stack_json(x)
    if isinstance(x, TagRef):
        d = {"tag": x.name}
        if x.count is not None:
            d["count"] = x.count
        return d
    if isinstance(x, Sym):
        if x.kind in ("item", "block"):
            return {x.kind: x.ref()}
        if x.kind == "expr":
            return {"expr": x.name}
        return {"expr": x.name}
    if isinstance(x, int):
        return {"item_id_expr": x}
    if isinstance(x, list):
        return [ing_json(y) for y in x]
    return {"expr": str(x)}


def clean(x):
    """Make any leftover interpreter value JSON-safe."""
    if isinstance(x, dict):
        return {str(k): clean(v) for k, v in x.items()}
    if isinstance(x, (list, tuple)):
        return [clean(v) for v in x]
    if isinstance(x, Char):
        return str(x)
    if isinstance(x, (str, int, float, bool)) or x is None:
        return x
    if isinstance(x, Stack):
        return clean(stack_json(x))
    if isinstance(x, (Sym, TagRef)):
        return clean(ing_json(x)) if isinstance(x, TagRef) or x.kind in ("item", "block") else {"expr": x.name if x.kind == "expr" else x.ref()}
    if isinstance(x, Lambda):
        return {"lambda": "unparsed"}
    return {"expr": repr(x)}


# ---------------------------------------------------------------- driver
FILES = {
    # system key -> (file stem, description, semantics notes)
    "shaped_crafting": ("shaped-crafting", "Shaped recipes for the 3x3 crafting grid (vanilla grid, BTW rows).",
        ["pattern rows use the characters in key; a space is an empty cell (read: CraftingRecipeList).",
         "A key value is a stack (count, optional meta), a tag, or a bare item/block (no meta given).",
         "meta 32767 means any meta (read: BulkRecipe, KilnRecipe use of 32767).",
         "Rows with a condition only apply while that difficulty parameter equals must_be (read: ConditionalRecipe).",
         "Rows with custom_class use a Java subclass for the result (colour averaging for wool); see custom-crafting.json."]),
    "shapeless_crafting": ("shapeless-crafting", "Shapeless recipes for the crafting grid.",
        ["inputs is an unordered list; a tag entry accepts any member of the tag (read).",
         "secondary_output_indicator marks extra items the recipe hands back, shown in recipe viewers (read: RecipeManager)."]),
    "smelting": ("smelting", "Furnace and oven smelting inputs (by item id) after BTW removed vanilla entries.",
        ["inputs are given by item id in the source, so there is no meta or count (read).",
         "xp is the experience float passed in the call (all 0.0 in BTW).",
         "extra_int is a 4th argument of the registry call: 2 for brick-like items, 3 for ore chunks. Its meaning is declared in the patched vanilla class, which is not in btw/** (unknown); probably a cook-time factor (inferred)."]),
    "campfire": ("campfire", "Campfire cooking: one input item id to one output stack.",
        ["Input is an item id, no meta (read: CampfireCraftingManager keys a map by item id)."]),
    "cauldron": ("cauldron", "Cauldron recipes (unstoked fire).",
        ["All inputs are consumed together; stack counts are required counts (read: BulkRecipe).",
         "A tag input with a count needs that many of any one member item (read: BulkRecipe.doesInventoryContainIngredients).",
         "No call adds a plain crucible recipe: crucible.json is empty by design."]),
    "stoked_cauldron": ("stoked-cauldron", "Cauldron recipes that need a stoked fire.", ["Same matching rules as cauldron (read)."]),
    "crucible": ("crucible", "Crucible recipes (unstoked fire). BTW defines none: every crucible recipe is stoked.",
        ["Zero calls to addCrucibleRecipe exist in the recipe lists (ran: grep)."]),
    "stoked_crucible": ("stoked-crucible", "Crucible recipes that need a stoked fire (melting tools, armour, glass, ingots).",
        ["Same matching rules as cauldron (read)."]),
    "millstone": ("millstone", "Mill stone recipes (grinding).", ["Same bulk matching rules as cauldron (read)."]),
    "loom": ("loom", "Loom recipes.",
        ["Each input stack count is expanded into that many single-item inputs (read: LoomCraftingManager.createRecipe); counts here are the original counts."]),
    "hopper_filtering": ("hopper-filtering", "Hopper filter recipes: item passing through a filter block.",
        ["input is the item dropped in, filter is the filter block in the hopper, hopper_output stays in the hopper, filtered_output falls through (read: HopperFilterRecipe).",
         "soul_recipe rows use soul sand as the filter and have no hopper_output (read: HopperFilteringCraftingManager.addSoulRecipe).",
         "Stack sizes above 1 are reset to 1 by the manager with a warning (read)."]),
    "kiln": ("kiln", "Kiln recipes: a placed block is cooked into item outputs.",
        ["metas lists the block metadata values that match; [32767] means any (read: KilnRecipe).",
         "cook_time_multiplier multiplies the base kiln cook time; default 1 (read: RecipeManager overloads). The base time is data for E2."]),
    "piston_packing": ("piston-packing", "Piston packing: items packed into a block.",
        ["output.block with output.meta is the packed block; secondary_outputs are items returned (for example a bucket) (read: PistonPackingRecipe).",
         "visual_output is only what recipe viewers show (read)."]),
    "saw": ("saw", "Saw recipes: a placed block is cut into item outputs.",
        ["metas lists matching block metadata values; [32767] means any (read: SawRecipe).",
         "Rows from helper addSubBlockRecipesToSaw use meta lists computed in RecipeManager: siding = even metas except 12 and 14, moulding = 0 to 11, corner = odd metas except 12 and 14 (read: getIsCorner is meta&1, isDecorative is meta>=12)."]),
    "soulforge": ("soulforge", "Soulforge recipes: a 4x4 grid.",
        ["pattern rows can be up to 4 characters, up to 4 rows (read: SoulforgeRecipeList patterns)."]),
    "turntable": ("turntable", "Turntable recipes: a block turned a number of times becomes another block.",
        ["rotations is how many turns are needed; ejected_items are dropped when it completes; output_block null means the block is removed (read: TurntableRecipe).",
         "effect custom means a sound or particle callback is attached; its content is not data here."]),
    "log_chopping": ("log-chopping", "Log chopping in the crafting grid: one axe plus one input.",
        ["Any axe plus exactly one input stack in the grid (read: LogChoppingRecipe.matches).",
         "output_low_quality and secondary_outputs_low_quality apply when the axe's tool material level is 1 or below (read: isLowQualityAxe)."]),
    "custom_crafting": ("custom-crafting", "Recipe classes that run code instead of fixed rows.",
        ["rows lists the classes registered directly into the crafting recipe list; classes lists every custom class the recipe lists use, with behaviour in our own words (read)."]),
}

CUSTOM_CLASSES = [
    {"class": "FishingRodBaitingRecipe", "kind": "shapeless-like, registered directly",
     "behaviour": "One fishing rod plus exactly one item from the fishing-bait tag, nothing else in the grid, gives a copy of the rod turned into the baited fishing rod (count 1).",
     "grid_size": 2, "source": "btw.crafting.recipe.types.customcrafting.FishingRodBaitingRecipe", "evidence": "read"},
    {"class": "KnittingRecipe", "kind": "shapeless-like, registered directly",
     "behaviour": "Knitting needles plus exactly two wool items (any colours) give one knitting item with durability value 599; its colour is the wool colour closest to the average colour of the two wool items.",
     "grid_size": 3, "source": "btw.crafting.recipe.types.customcrafting.KnittingRecipe", "evidence": "read"},
    {"class": "WoolArmorRecipe", "kind": "shaped result class (custom_class on shaped rows)",
     "behaviour": "Normal shaped match. When the result is wool armour, its colour is set to the average colour of the wool in the grid.",
     "source": "btw.crafting.recipe.types.customcrafting.WoolArmorRecipe", "evidence": "read"},
    {"class": "WoolBlockRecipe", "kind": "shaped result class (custom_class on shaped rows)",
     "behaviour": "Normal shaped match. The result wool block gets the dye colour index closest to the average colour of the wool in the grid, flipped with the dye-to-wool flip (15 minus index).",
     "source": "btw.crafting.recipe.types.customcrafting.WoolBlockRecipe", "evidence": "read for the flow; (inferred) for the flip being 15 minus index"},
    {"class": "ConditionalRecipe", "kind": "wrapper",
     "behaviour": "Wraps another grid recipe and only lets it match while a predicate on the world is true. In the recipe lists the predicate is always a difficulty parameter (CanMakeEasyStoneTools, CanCraftTorchesFromCoal); rows carry it as condition.",
     "source": "btw.crafting.recipe.types.customcrafting.ConditionalRecipe", "evidence": "read"},
    {"class": "LogChoppingRecipe", "kind": "grid recipe, data in log-chopping.json",
     "behaviour": "One axe plus exactly one matching input in the grid. Output and secondary outputs come from the row; the low-quality variant applies when the axe material level is 1 or below.",
     "source": "btw.crafting.recipe.types.customcrafting.LogChoppingRecipe", "evidence": "read"},
]

SINK_RE = [
    r"RecipeManager\.(?:add|remove)\w+\s*\(",
    r"CraftingManager\s*\.\s*(?:getInstance\(\)|instance)\s*\.\s*addRecipe\s*\(",
    r"SmeltingRecipeRegistry\.getInstance\(\)\s*\.\s*(?:addSmelting|method_3488)\s*\(",
    r"getRecipeMap\(\)\s*\.\s*remove\s*\(",
    r"getAllRecipes\(\)\s*\.\s*add\s*\(",
]


def text_sites(src, helper_free=True):
    """Count call sites in the source text that can add or remove a recipe."""
    clean_src = re.sub(r"//[^\n]*|/\*.*?\*/", "", src, flags=re.S)
    n = 0
    for rx in SINK_RE:
        n += len(re.findall(rx, clean_src, flags=re.S))
    return n


def regex_expected(src):
    """Second, independent count: sink call sites x enclosing for-loop trip counts (read from the loop header by regex).
    Helper methods called more than once multiply their sites by the number of calls. Branches (if) are not modelled,
    so a difference can only come from an if."""
    text = re.sub(r"//[^\n]*|/\*.*?\*/", "", src, flags=re.S)
    lines = text.split("\n")
    loop_re = re.compile(r"for\s*\(\s*int\s+(\w+)\s*=\s*(\d+)\s*;\s*\1\s*(<|<=)\s*(\d+)\s*;")
    sink_start = re.compile("|".join(SINK_RE), re.S)
    starts, off = [], 0
    for ln in lines:
        starts.append(off)
        off += len(ln) + 1
    hits_per_line = collections.Counter()
    import bisect
    for m in sink_start.finditer(text):
        hits_per_line[bisect.bisect_right(starts, m.start()) - 1] += 1
    # method boundaries
    meth_re = re.compile(r"^\s{3}(?:public|private|protected)?\s*(?:static\s+)?[\w<>\[\],\s]+?\s(\w+)\s*\(")
    per_method = collections.Counter()
    depth, loops, cur = 0, [], None
    for li, ln in enumerate(lines):
        m = meth_re.match(ln)
        if m and depth == 1 and "=" not in ln.split("(")[0]:
            cur = m.group(1)
        lm = loop_re.search(ln)
        opens, closes = ln.count("{"), ln.count("}")
        if lm:
            lo, hi = int(lm.group(2)), int(lm.group(4))
            trips = (hi - lo) + (1 if lm.group(3) == "<=" else 0)
            loops.append((depth + 1, trips))
        # sink starts on this line (joined statements: count by regex on the line)
        n = hits_per_line[li]
        if "addSubBlockRecipesToSaw" in ln and "RecipeManager" in ln:
            n += 4  # that helper adds 5 saw rows per call
        if n and cur and cur != "addSubBlockRecipesOfType":
            mult = 1
            for _, t in loops:
                mult *= t
            per_method[cur] += n * mult
        depth += opens - closes
        loops = [(d, t) for d, t in loops if d <= depth or (d == depth + 1 and opens > closes)]
        loops = [(d, t) for d, t in loops if depth >= d]
    total = 0
    # helper addSubBlockRecipesOfType: 11 rows per call, plus 2 more when the last argument is the literal true
    for call in re.findall(r"(?<![\w.])addSubBlockRecipesOfType\(([^;]*?)\);", text, flags=re.S):
        last = call.strip().split(",")[-1].strip()
        if last in ("true", "false"):
            total += 13 if last == "true" else 11
    for meth, n in per_method.items():
        calls = len(re.findall(r"(?<![\w.])" + re.escape(meth) + r"\s*\(", text)) - 1  # minus the declaration
        if meth == "addRecipes":
            calls = 1
        if calls < 0:
            calls = 0
        total += n * (calls if calls > 1 or meth != "addRecipes" else 1)
    return total


def write_json(path, obj):
    path.write_text(json.dumps(clean(obj), indent=1, ensure_ascii=False) + "\n", encoding="utf-8")


def outputs(it, srcs, report):
    OUT.mkdir(parents=True, exist_ok=True)
    by_sys = collections.defaultdict(list)
    for r in it.rows:
        by_sys[r.system].append(r)
    # site statistics per class
    list_classes = [c for c in srcs if c != "RecipeManager"]
    hit_sites = collections.defaultdict(set)
    exec_count = collections.Counter()
    for r in it.rows:
        if r.site:
            hit_sites[r.site[0]].add(r.site)
            exec_count[r.site] += 1
    for kind, data, cls, meth, site in it.removed:
        if site:
            hit_sites[site[0]].add(site)
            exec_count[site] += 1
    # The regex count does not model if/else. Two blocks in CraftingRecipeList are the only places where it differs:
    # `if (strata < 2) {..} else {..}` (3 loop trips, two sinks in each branch, so 6 too many) and `if (iWoodType == 0)` (5 trips, 1 sink, so 4 too many).
    explained = {"CraftingRecipeList": -10}
    comp_sites = {}
    for c in list_classes:
        comp_sites[c] = {"call_sites_in_text": text_sites(srcs[c]), "call_sites_executed": len(hit_sites[c]),
                         "recipes_and_removals_produced": sum(exec_count[x] for x in hit_sites[c]),
                         "regex_expected_with_loops_and_helpers": regex_expected(srcs[c]),
                         "explained_if_else_difference": explained.get(c, 0)}
        comp_sites[c]["counts_agree"] = (comp_sites[c]["recipes_and_removals_produced"]
                                         == comp_sites[c]["regex_expected_with_loops_and_helpers"] + comp_sites[c]["explained_if_else_difference"]
                                         and comp_sites[c]["call_sites_in_text"] == comp_sites[c]["call_sites_executed"])
    loops = [l for l in it.loops if l["trips"] > 0 or True]
    loop_summary = collections.defaultdict(list)
    for l in loops:
        loop_summary[l["where"]].append(l["trips"])
    system_class = {}
    for sysn, rows in by_sys.items():
        system_class[sysn] = sorted({PKG + r.site[0] for r in rows if r.site})
    files = {}
    for sysn, (stem, desc, sem) in FILES.items():
        rows = [clean(r.data) for r in by_sys.get(sysn, [])]
        for row in rows:
            row.pop("system", None)
        sites = {r.site for r in by_sys.get(sysn, []) if r.site}
        classes_for = sorted({s[0] for s in sites})
        sys_loops = {w: t for w, t in loop_summary.items() if any(w.startswith(c + ".") for c in classes_for)}
        obj = {
            "system": sysn,
            "description": desc,
            "semantics": sem,
            "source_classes": [PKG + c for c in classes_for],
            "row_count": len(rows),
            "distinct_call_sites": len(sites),
            "rows": rows,
        }
        if sysn == "custom_crafting":
            obj["classes"] = CUSTOM_CLASSES
        write_json(OUT / f"{stem}.json", obj)
        files[stem] = len(rows)
    # bulk crafting: a shared engine, no rows of its own
    bulk_systems = ["cauldron", "stoked_cauldron", "crucible", "stoked_crucible", "millstone", "loom"]
    write_json(OUT / "bulk-crafting.json", {
        "system": "bulk_crafting",
        "description": "Shared engine behind cauldron, stoked cauldron, crucible, stoked crucible, mill stone and loom. It has no recipes of its own; each user keeps its rows in its own file.",
        "systems_and_row_counts": {x: len(by_sys.get(x, [])) for x in bulk_systems},
        "semantics": [
            "A recipe is a list of input stacks or tag entries and a list of output stacks (read: btw.crafting.recipe.types.BulkRecipe).",
            "A stack input is satisfied when the container holds at least count items of that id with the given meta; meta 32767 means any (read: BulkRecipe.doesInventoryContainIngredients).",
            "A tag input is satisfied when at least one member item of the tag is present in the stated count; only one member is consumed (read: BulkRecipe).",
            "Every row here has the metadata-exclusive flag off, because the add methods always pass false (read: BulkCraftingManager.addRecipe).",
            "Recipes are tried in the order they were added and the first match wins (read: BulkCraftingManager.getCraftingResult); row order in the files is that order.",
            "The loom splits a stack of count n into n single inputs before matching (read: LoomCraftingManager.createRecipe)."],
        "source_classes": ["btw.crafting.manager.BulkCraftingManager", "btw.crafting.recipe.types.BulkRecipe", "btw.crafting.manager.LoomCraftingManager"],
        "evidence": "read"})
    # removed vanilla
    rem = []
    for kind, data, cls, meth, site in it.removed:
        d = clean(data)
        if isinstance(d, dict):
            d.pop("system", None)
            d.pop("source", None)
            row = {"kind": kind, **d}
        else:
            row = {"kind": kind, "input": d}
        row["source"] = f"{PKG}{cls}.{meth}"
        rem.append(row)
    write_json(OUT / "removed-vanilla.json", {
        "description": "Vanilla recipes that BTW removes at start-up (so ports must not offer them).",
        "semantics": ["kind shaped_crafting or shapeless_crafting rows give the removed grid recipe in the same shape as the add rows.",
                      "kind smelting rows give the removed vanilla furnace input by item or block id (read: SmeltingRecipeList.removeVanillaSmeltingRecipes)."],
        "row_count": len(rem), "rows": rem})
    files["removed-vanilla"] = len(rem)
    write_json(OUT / "_completeness.json", {
        "generated_by": "tools/extract_recipes.py",
        "per_class": comp_sites, "loops_expanded": {k: v for k, v in sorted(loop_summary.items())},
        "interpreter_errors": report["errors"], "interpreter_warnings": report["warnings"],
        "files": files})
    return files, comp_sites


def main():
    classes = {}
    srcs = {}
    for f in sorted(RECIPE_DIR.glob("*RecipeList.java")) + [RECIPE_DIR / "RecipeManager.java"]:
        cname, methods, statics, src = parse_class(f)
        classes[cname] = {"methods": methods, "statics": statics, "fields": {}, "path": f}
        srcs[cname] = src
    it = Interp(classes)
    for cname, c in classes.items():
        for st in c["statics"]:
            if st[0] == "field":
                it.cur_class = cname
                try:
                    c["fields"][st[1]] = it.ev(st[2], {})
                except Exception:
                    pass
    # (read) RecipeManager static block: siding = not corner, not 12/14; moulding = not decorative; corner = corner, not 12/14
    # with getIsCorner(m) = (m & 1) > 0 and isDecorative(m) = m >= 12
    classes["RecipeManager"]["fields"]["sidingMetas"] = [i for i in range(16) if i not in (12, 14) and not (i & 1)]
    classes["RecipeManager"]["fields"]["mouldingMetas"] = [i for i in range(16) if not i >= 12]
    classes["RecipeManager"]["fields"]["cornerMetas"] = [i for i in range(16) if i not in (12, 14) and (i & 1)]
    order = ["CraftingRecipeList", "SoulforgeRecipeList", "CauldronRecipeList", "CrucibleRecipeList", "HopperRecipeList",
             "KilnRecipeList", "MillstoneRecipeList", "PistonPackingRecipeList", "SawRecipeList", "SmeltingRecipeList",
             "TurntableRecipeList", "LoomRecipeList"]  # same order as RecipeManager.addAllModRecipes
    errors = []
    for cname in order:
        it.cur_class, it.cur_method = cname, "addRecipes"
        try:
            it.invoke(cname, "addRecipes", [])
        except Exception as ex:
            errors.append(f"{cname}: {type(ex).__name__}: {ex}")
    report = {"errors": errors, "warnings": dict(it.warnings)}
    return it, srcs, report


if __name__ == "__main__":
    it, srcs, report = main()
    if "--dry" in sys.argv:
        print(collections.Counter(r.system for r in it.rows), report)
        sys.exit(0)
    files, comp = outputs(it, srcs, report)
    print("rows per file:", files)
    for c, v in comp.items():
        print(f"{c}: {v}")
    print("errors:", report["errors"], "warnings:", report["warnings"])
    bad = [c for c, v in comp.items() if not v["counts_agree"]]
    if report["errors"] or bad:
        print("INCOMPLETE:", bad)
        sys.exit(1)
