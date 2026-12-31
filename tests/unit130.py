from pathlib import Path
import subprocess,hashlib
build=Path('work/build')
import os
j=Path(os.environ.get('JAVA_HOME','.'))/'bin'
jar=build/'nfi-test.jar'
cp=str(jar)+';'+(build/'classpath.txt').read_text('utf8')
out=build/'unit130'
out.mkdir(exist_ok=True)
Path('work/130').mkdir(exist_ok=True)
subprocess.run([j/'javac.exe','-proc:none','--release','8','-Xlint:-options','-encoding','UTF-8','-cp',cp,'-d',out,Path(__file__).with_name('Unit130.java') if Path(__file__).with_name('Unit130.java').exists() else Path('work/test/Unit130.java')],check=True)
# Compile-only stubs have no method bodies. Use local remapped classes for class verification.
libs=Path(os.environ['APPDATA'])/'PrismLauncher/libraries'
runtime=out/'local-runtime.jar'
if not runtime.exists():
    tool=out/'Srg.java'
    tool.write_text(Path('Srg.java').read_text('utf8').replace('ClassReader.SKIP_CODE|ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES','ClassReader.EXPAND_FRAMES').replace('if(type.equals("net/minecraft/inventory/Slot"))','if(false)'), 'utf8')
    subprocess.run([j/'javac.exe','-proc:none','-cp',cp,'-d',out,tool],check=True)
    subprocess.run([j/'java.exe','-cp',str(out)+';'+cp,'Srg',build/'mapping.tsrg',runtime,
        next(libs.glob('com/mojang/minecraft/1.7.10/*client.jar')),next(libs.glob('net/minecraftforge/forge/1.7.10-10.13.4.1614-1.7.10/*universal.jar'))],check=True)
cp=str(runtime)+';'+cp
result=subprocess.run([j/'java.exe','-cp',str(out)+';'+cp,'mycraft.yuyears.neofavoriteitems.legacy.Unit130'],capture_output=True)
if result.returncode:raise SystemExit(result.stderr.decode('utf8','replace')[:1300])
msg=result.stdout.decode('utf8','replace').strip()
assert 'NFI_130 unit PASS' in msg
print(msg)
Path('work/130/unit.txt').write_text(hashlib.sha256(jar.read_bytes()).hexdigest()+'\n'+msg+'\n','utf8')
