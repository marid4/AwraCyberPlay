#!/usr/bin/env python3
"""
Mi TV 4A Manager - connect, view/debloat apps, set launcher & wallpaper.
Reference: vgscity/vgs-cleantv (https://github.com/vgscity/vgs-cleantv)
           CleanYourTV (https://github.com/Gathin23/cleanyourtv)
Targets: Xiaomi Mi TV 4A (MiTV-MOOQ1, tarzan, Android TV 9/10) and similar.

Requires: adb (Android platform-tools). On Termux: pkg install android-tools
"""
from __future__ import annotations
import argparse, json, os, re, shlex, subprocess, sys, textwrap, time
from pathlib import Path

# ---- Mi TV 4A / tarzan debloat candidates (from CleanYourTV xiaomi-mi-tv-4a + vgs-cleantv data) ----
# Each: (package, group, note, recommended_default_mark)
DEBLOAT = [
    ("com.miui.tv.analytics", "Xiaomi telemetry", "Analytics", True),
    ("com.xiaomi.statistic", "Xiaomi telemetry", "Statistics", True),
    ("com.mitv.tvhome.atv", "PatchWall / content rows", "PatchWall ATV rows", True),
    ("com.mitv.tvhome.michannel", "PatchWall / content rows", "Mi channels", True),
    ("com.mitv.tvhome.mitvplus", "PatchWall / content rows", "Mi TV+ / promos", True),
    ("com.xm.webcontent", "PatchWall / content rows", "Promo web content", True),
    ("com.xiaomi.floatingframe", "PatchWall / content rows", "Floating promo overlay", True),
    ("com.xiaomi.mitv.tvmanager", "Xiaomi background services", "TV Manager cleaner", True),
    ("com.xiaomi.mitv.smartshare", "Xiaomi background services", "Smart share", True),
    ("com.mitv.milinkservice", "Xiaomi background services", "Mi Cast (Chromecast still works)", False),
    ("com.xiaomi.mitv.updateservice", "Xiaomi background services", "Firmware updates - re-enable to check updates", False),
    ("com.xiaomi.amazon.alexa", "Xiaomi background services", "Alexa bridge", True),
    ("android.autoinstalls.config.xiaomi.amelie", "Xiaomi background services", "Partner auto-installs", False),
    ("com.xiaomi.mimusic2", "Preloaded apps", "Mi Music", True),
    ("com.google.android.play.games", "Preloaded apps", "Play Games", True),
    ("com.google.android.feedback", "Preloaded apps", "Feedback", True),
    ("com.google.android.apps.tachyon", "Preloaded apps", "Google Duo", True),
    ("fusion.android.tv.demo", "Preloaded apps", "Retail demo", True),
    ("com.google.android.tvrecommendations", "Launcher/recommendations", "Recommendation rows", True),
    ("com.google.android.leanbacklauncher.recommendations", "Launcher/recommendations", "Leanback recs", True),
    # Google TV 11 / A43-2025 tarzan extras (optional)
    ("com.xiaomi.tvqs.overseas", "Xiaomi telemetry (some builds)", "TV Quality Service", True),
    ("com.netflix.ninja", "Preloaded streaming (optional)", "Netflix - keep if used", False),
    ("com.amazon.amazonvideo.livingroom", "Preloaded streaming (optional)", "Prime Video - keep if used", False),
    ("com.google.android.youtube.tvmusic", "Preloaded streaming (optional)", "YouTube Music", False),
    ("com.google.android.videos", "Preloaded streaming (optional)", "Play Movies", False),
]

# Never disable automatically - core/safety (inspired by vgs-cleantv/CleanYourTV guards)
PROTECTED_EXACT = {
    "android","com.android.systemui","com.android.vending","com.google.android.gms",
    "com.google.android.gsf","com.android.bluetooth","com.android.tv.settings","com.android.settings",
    "com.android.shell","com.android.phone","com.android.packageinstaller","com.google.android.packageinstaller",
    "com.android.permissioncontroller","com.google.android.permissioncontroller","com.android.inputdevices",
    "com.google.android.webview","com.android.webview","com.android.externalstorage","com.android.keychain",
    "com.android.location.fused","com.google.android.tv.remote.service","com.google.android.tvlauncher",
    "com.google.android.apps.tv.launcherx","com.google.android.leanbacklauncher","com.mitv.tvhome",
    "com.gathin.tvhome","com.ts.launcher",
}
PROTECTED_PREFIX = ("com.android.providers.","com.android.networkstack","com.google.android.networkstack")
CORE_RE = re.compile(r"^(android|android\.ext\.(services|shared)|com\.android\.sdksandbox|com\.android\.location\.fused|"
                     r"com\.android\.systemui|com\.android\.shell|com\.android\.phone|com\.android\.settings|"
                     r"com\.android\.tv\.settings|com\.(google\.)?android\.(permissioncontroller|packageinstaller|"
                     r"ext\.services|ext\.shared|modulemetadata)|com\.google\.android\.overlay\.modules.*|"
                     r"com\.android\.providers\..*|com\.cltv\.mal|com\.mediatek\.(tis|tv\.service|tv\.agent))$")
CORE_OK = re.compile(r"^com\.android\.providers\.(calendar|contacts|userdictionary|blockednumber)$")
RISKY_HINTS = ("tvinput","tvservice","tv.service","inputmethod","bluetooth","rcu","remote","autopair","keyboard","ime","livetv","tvcenter","hdmi","cec","setupwizard")

KNOWN_LAUNCHERS = [
    "com.google.android.tvlauncher",
    "com.google.android.apps.tv.launcherx",
    "com.google.android.leanbacklauncher",
    "com.mitv.tvhome",
    "com.gathin.tvhome",
    "com.ts.launcher",
]

ADB = os.environ.get("ADB", "adb")
STATE_FILE = Path(os.environ.get("MITV4A_STATE", Path.home()/".mitv4a_manager.json"))

def run(args, check=False, timeout=60):
    try:
        p = subprocess.run(args, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, timeout=timeout)
        out = p.stdout.decode("utf-8","replace").replace("\r","")
        if check and p.returncode: raise RuntimeError(out.strip())
        return p.returncode, out
    except FileNotFoundError:
        return 127, f"Command not found: {args[0]}\n"
    except subprocess.TimeoutExpired:
        return 124, "TIMEOUT\n"

def adb(*a, serial=None, timeout=60):
    cmd = [ADB]
    if serial: cmd += ["-s", serial]
    cmd += list(a)
    return run(cmd, timeout=timeout)

def adb_shell(cmd, serial=None, timeout=60):
    return adb("shell", cmd, serial=serial, timeout=timeout)

def is_protected(pkg):
    if pkg in PROTECTED_EXACT: return "protected core/system"
    if any(pkg.startswith(p) for p in PROTECTED_PREFIX): return "protected provider/network"
    if CORE_RE.match(pkg) and not CORE_OK.match(pkg): return "core Android/TV middleware (boot/input risk)"
    return None

def risky_hint(pkg):
    p=pkg.lower()
    for h in RISKY_HINTS:
        if h in p: return h
    return None

def load_state():
    if STATE_FILE.exists():
        try: return json.loads(STATE_FILE.read_text())
        except Exception: pass
    return {"serial": None, "marked": [], "disabled_by_tool": [], "stock_launcher": None}

def save_state(s): STATE_FILE.write_text(json.dumps(s, indent=2, ensure_ascii=False))

def parse_packages(out):
    pkgs=[]
    for l in out.splitlines():
        l=l.strip()
        if l.startswith("package:"): pkgs.append(l.split(":",1)[1].strip())
    return sorted(set(pkgs))

def device_info(serial):
    props = {}
    _,o = adb_shell("getprop", serial=serial)
    for m in re.finditer(r"\[([^\]]+)\]: \[([^\]]*)\]", o):
        props[m.group(1)] = m.group(2)
    g = lambda *k: next((props.get(x) for x in k if props.get(x)), "")
    return {
        "model": g("ro.product.model"),
        "brand": g("ro.product.brand","ro.product.manufacturer"),
        "device": g("ro.product.device"),
        "name": g("ro.product.name"),
        "android": g("ro.build.version.release"),
        "sdk": g("ro.build.version.sdk"),
        "serialno": g("ro.serialno","ro.boot.serialno"),
    }, props

def current_home(serial):
    _,o = adb_shell("cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME", serial=serial)
    lines=[l.strip() for l in o.splitlines() if l.strip() and "/" in l]
    return lines[-1] if lines else ""

def list_home_candidates(serial):
    _,o = adb_shell("cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME", serial=serial)
    c=[]
    for l in o.splitlines():
        m=re.search(r"([A-Za-z0-9_.]+)/([A-Za-z0-9_.$]+)", l)
        if m: c.append(m.group(0))
    return c

def list_installed(serial, all_users=False):
    _,o = adb_shell("pm list packages" + (" -u" if all_users else ""), serial=serial)
    return parse_packages(o)

def list_disabled(serial):
    _,o = adb_shell("pm list packages -d", serial=serial)
    return set(parse_packages(o))

def list_third_party(serial):
    _,o = adb_shell("pm list packages -3", serial=serial)
    return set(parse_packages(o))

def cmd_connect(args, st):
    host = args.host
    if not host:
        host = input("TV IP[:port] (default port 5555): ").strip()
    if not host: return
    if ":" not in host: host = host+":5555"
    print(f"Connecting to {host} ...")
    c,o = adb("connect", host, timeout=20)
    print(o.strip() or "(no output)")
    if c==127:
        print("adb not found. Install Android platform-tools and ensure `adb` is in PATH.")
        print("Termux: pkg install android-tools")
        return
    # pick serial
    serial = host
    _,devs = adb("devices")
    for l in devs.splitlines()[1:]:
        if l.strip().endswith("device"):
            serial = l.split()[0]; break
    st["serial"]=serial; save_state(st)
    info,_ = device_info(serial)
    print(f"Connected: {info.get('brand','')} {info.get('model','')} (Android {info.get('android','')}, SDK {info.get('sdk','')}) device={info.get('device','')}")

def need_serial(st, args):
    s = getattr(args,"serial",None) or st.get("serial")
    if not s:
        print("No device selected. Run: connect <ip>  or pass --serial"); sys.exit(2)
    return s

def cmd_info(args, st):
    s=need_serial(st,args); info,_=device_info(s)
    print(json.dumps(info, indent=2, ensure_ascii=False))
    print("Home:", current_home(s))
    print("Home candidates:"); [print("  -",c) for c in list_home_candidates(s)]

def debloat_view(serial):
    installed=set(list_installed(serial))
    disabled=list_disabled(serial)
    rows=[]
    for pkg,grp,note,rec in DEBLOAT:
        rows.append({"pkg":pkg,"group":grp,"note":note,"recommended":rec,
                     "installed":pkg in installed,"disabled":pkg in disabled,
                     "protected":is_protected(pkg),"risky":risky_hint(pkg)})
    # also show installed xiaomi/mitv/google promo-like not in list? (light)
    extra=[]
    for p in sorted(installed):
        if any(p==r["pkg"] for r in rows): continue
        if any(k in p for k in ("analytics","statistic","feedback","patchwall","tvhome.atv","michannel","floatingframe","webcontent","demo")):
            if not is_protected(p): extra.append(p)
    return rows, extra

def cmd_list(args, st):
    s=need_serial(st,args)
    rows,extra=debloat_view(s)
    marked=set(st.get("marked",[]))
    print(f"{'M':1} {'S':1} {'I':1} {'D':1}  Package | Group | Note")
    print("-"*100)
    for r in rows:
        if args.installed_only and not r["installed"]: continue
        m="*" if r["pkg"] in marked or (not st.get("marked") and r["recommended"] and r["installed"] and not r["protected"]) else " "
        sflag="P" if r["protected"] else ("!" if r["risky"] else " ")
        iflag="Y" if r["installed"] else "-"
        dflag="d" if r["disabled"] else " "
        print(f"{m} {sflag} {iflag} {dflag}  {r['pkg']} | {r['group']} | {r['note']}")
    if extra and not args.installed_only:
        print("\nOther installed candidates (review manually):")
        for p in extra: print("   ? Y    ", p)

def cmd_scan(args, st):
    s=need_serial(st,args)
    installed=sorted(list_installed(s))
    third=list_third_party(s); disabled=list_disabled(s)
    q=(args.query or "").lower()
    for p in installed:
        if q and q not in p.lower(): continue
        flags=[]
        if p in third: flags.append("user")
        if p in disabled: flags.append("disabled")
        prot=is_protected(p); 
        if prot: flags.append("PROTECTED")
        print(f"{p}\t[{','.join(flags) or 'system'}]")
    print(f"\nTotal: {len(installed)} (use --query to filter)")

def cmd_mark(args, st):
    pkgs=args.packages
    if not pkgs:
        print("Usage: mark <pkg> [pkg...]\n       mark --recommended   (mark recommended installed debloat)\n       mark --clear")
        return
    marked=set(st.get("marked",[]))
    if args.clear: marked=set()
    elif args.recommended:
        s=need_serial(st,args); rows,_=debloat_view(s)
        for r in rows:
            if r["recommended"] and r["installed"] and not r["protected"] and not r["disabled"]:
                marked.add(r["pkg"])
    else:
        for p in pkgs:
            if p.startswith("-"): marked.discard(p[1:])
            else: marked.add(p)
    st["marked"]=sorted(marked); save_state(st)
    print(f"Marked {len(st['marked'])} package(s).")
    for p in st["marked"]: print("  *",p)

def cmd_apply(args, st):
    s=need_serial(st,args)
    marked=st.get("marked",[])
    if not marked:
        print("No packages marked. Use: mark --recommended  OR  mark <pkg> ..."); return
    if not args.yes:
        print("Will disable for user 0 (reversible):")
        for p in marked: print("  -",p)
        if input("Type YES to continue: ").strip()!="YES": print("Cancelled."); return
    ok=[]; fail=[]
    for p in marked:
        prot=is_protected(p)
        if prot and not args.force: print(f"SKIP {p}: {prot}"); fail.append((p,prot)); continue
        hint=risky_hint(p)
        if hint and not args.force: print(f"SKIP {p}: risky keyword '{hint}' (use --force to override)"); fail.append((p,hint)); continue
        c,o=adb_shell(f"pm disable-user --user 0 {shlex.quote(p)}", serial=s, timeout=30)
        o=o.strip().splitlines()[-1] if o.strip() else f"rc={c}"
        if "disabled" in o.lower() or "new state" in o.lower():
            print("OK  ", p); ok.append(p)
        else:
            print("FAIL", p, "->", o); fail.append((p,o))
    st["disabled_by_tool"]=sorted(set(st.get("disabled_by_tool",[]))|set(ok))
    st["marked"]=[p for p in marked if p not in ok]; save_state(st)
    print(f"\nDone: {len(ok)} disabled, {len(fail)} skipped/failed. Re-enable: enable <pkg>")

def cmd_enable(args, st):
    s=need_serial(st,args)
    for p in args.packages:
        c,o=adb_shell(f"pm enable {shlex.quote(p)}", serial=s, timeout=30)
        print(p, "->", (o.strip().splitlines()[-1] if o.strip() else c))

def cmd_restore(args, st):
    s=need_serial(st,args)
    pkgs=args.packages or st.get("disabled_by_tool",[])
    if not pkgs: print("Nothing to restore (no history). Use: restore <pkg> ..."); return
    cmd_enable(argparse.Namespace(packages=pkgs, serial=s), st)

def cmd_launchers(args, st):
    s=need_serial(st,args)
    print("Current HOME:", current_home(s))
    print("Candidates:")
    for c in list_home_candidates(s): print("  ", c)
    print("Known stock/custom launchers:", ", ".join(KNOWN_LAUNCHERS))

def cmd_set_launcher(args, st):
    s=need_serial(st,args)
    comp=args.component
    if not comp:
        print("Usage: set-launcher <package/Activity> [--disable-old <package>]")
        print("Example: set-launcher com.mitv.tvhome/.MainActivity")
        print("Current:", current_home(s)); return
    if "/" not in comp:
        # try to resolve
        _,o=adb_shell(f"cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME -c android.intent.category.LEANBACK_LAUNCHER {shlex.quote(comp)}", serial=s)
        lines=[l.strip() for l in o.splitlines() if "/" in l and not l.startswith("No")]
        if lines: comp=lines[-1]
    if args.disable_old:
        old=args.disable_old
        if old == "auto":
            cur=current_home(s).split("/")[0]
            old=cur if cur and cur!=comp.split("/")[0] and cur!="android" else None
        if old:
            st["stock_launcher"]=old; save_state(st)
            print("Disabling old launcher:", old)
            adb_shell(f"pm disable-user --user 0 {shlex.quote(old)}", serial=s)
    adb_shell(f"cmd package set-home-activity --user 0 {shlex.quote(comp)}", serial=s)
    print("Set home ->", comp)
    adb_shell("input keyevent KEYCODE_HOME", serial=s)
    print("Now HOME:", current_home(s))

def cmd_set_wallpaper(args, st):
    s=need_serial(st,args)
    img=args.image
    if not img or not os.path.isfile(img):
        print("Usage: set-wallpaper <local-image.jpg> [--method auto|launcher|media-scan]")
        print("Methods: auto tries common approaches. 'launcher' writes config hint for CleanYourTV/VGS-style launchers.")
        return
    remote="/sdcard/Download/mitv4a_wallpaper.jpg"
    print("Pushing", img, "->", remote)
    c,o=adb("push", img, remote, serial=s, timeout=120); print(o.strip())
    if c!=0: print("Push failed."); return
    # Try to set as backdrop for launchers that read /sdcard or media; also trigger media scan
    adb_shell(f"am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file://{remote}", serial=s)
    # For CleanYourTV/gathin.tvhome: wallpaper can be placed as theme file on device storage paths vary.
    # We copy to common locations and also to app's external files if accessible.
    gathin="/sdcard/Android/data/com.gathin.tvhome/files/wallpaper.jpg"
    adb_shell(f"mkdir -p /sdcard/Android/data/com.gathin.tvhome/files && cp {remote} {gathin} 2>/dev/null; echo done", serial=s)
    adb_shell("am broadcast -a zone.vgs.cleantv.RELOAD_CONFIG -p com.gathin.tvhome 2>/dev/null; true", serial=s)
    adb_shell("am broadcast -a com.gathin.tvhome.RELOAD 2>/dev/null; true", serial=s)
    print("Wallpaper pushed to:", remote)
    print("If using CleanYourTV/VGS Home, wallpaper was also copied to:", gathin)
    print("Note: Stock Android TV/Google TV wallpaper depends on the launcher/app in use.")
    print("      For full VGS CleanTV wallpaper/config control, use the VGS CleanTV app or its launcher config.")

def cmd_install_apk(args, st):
    s=need_serial(st,args)
    apk=args.apk
    if not apk or not os.path.isfile(apk): print("Usage: install-apk <file.apk>"); return
    print("Installing", apk)
    c,o=adb("install","-r",apk, serial=s, timeout=180); print(o.strip())

def main():
    st=load_state()
    p=argparse.ArgumentParser(prog="mitv4a_manager.py", description="Mi TV 4A debloat/launcher/wallpaper manager (ADB)")
    p.add_argument("--serial","-s", help="adb serial/IP:port")
    sub=p.add_subparsers(dest="cmd")
    c=sub.add_parser("connect"); c.add_argument("host", nargs="?"); c.set_defaults(func=cmd_connect)
    c=sub.add_parser("info"); c.set_defaults(func=cmd_info)
    c=sub.add_parser("list", help="show Mi TV 4A debloat candidates with status/marks"); c.add_argument("--installed-only",action="store_true"); c.set_defaults(func=cmd_list)
    c=sub.add_parser("scan", help="scan installed packages"); c.add_argument("--query","-q"); c.set_defaults(func=cmd_scan)
    c=sub.add_parser("mark", help="mark packages for debloat"); c.add_argument("packages",nargs="*"); c.add_argument("--recommended",action="store_true"); c.add_argument("--clear",action="store_true"); c.set_defaults(func=cmd_mark)
    c=sub.add_parser("apply", help="disable marked packages (reversible)"); c.add_argument("--yes","-y",action="store_true"); c.add_argument("--force",action="store_true"); c.set_defaults(func=cmd_apply)
    c=sub.add_parser("enable", help="re-enable package(s)"); c.add_argument("packages",nargs="+"); c.set_defaults(func=cmd_enable)
    c=sub.add_parser("restore", help="re-enable packages disabled by this tool"); c.add_argument("packages",nargs="*"); c.set_defaults(func=cmd_restore)
    c=sub.add_parser("launchers"); c.set_defaults(func=cmd_launchers)
    c=sub.add_parser("set-launcher"); c.add_argument("component",nargs="?"); c.add_argument("--disable-old",nargs="?",const="auto"); c.set_defaults(func=cmd_set_launcher)
    c=sub.add_parser("set-wallpaper"); c.add_argument("image",nargs="?"); c.add_argument("--method",default="auto"); c.set_defaults(func=cmd_set_wallpaper)
    c=sub.add_parser("install-apk"); c.add_argument("apk",nargs="?"); c.set_defaults(func=cmd_install_apk)
    args=p.parse_args()
    if not args.cmd: p.print_help(); print("\nTip: connect <TV_IP>  ->  list  ->  mark --recommended  ->  apply"); return
    args.func(args, st)

if __name__=="__main__": main()
