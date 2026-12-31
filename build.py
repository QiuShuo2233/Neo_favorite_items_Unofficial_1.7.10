"""Build the Forge 1.7.10 mod from locally installed Prism libraries."""
import argparse
import lzma
import os
import subprocess
import zipfile
from pathlib import Path

parser = argparse.ArgumentParser()
parser.add_argument('--libraries',type=Path,default=Path(os.getenv('APPDATA','.'))/'PrismLauncher/libraries')
parser.add_argument('--jdk',type=Path,default=Path(os.getenv('JAVA_HOME','.')))
args = parser.parse_args()
build = Path('work/build')
build.mkdir(parents=True, exist_ok=True)
def run(tool,*params):
    binary = args.jdk/'bin'/tool
    subprocess.run([str(binary) if binary.parent.is_dir() else tool,*map(str,params)],check=True)

def library(pattern):
    matches = sorted(args.libraries.glob(pattern))
    if len(matches)!=1:
        raise ValueError(f'Expected one library for {pattern}, found {matches}')
    return matches[0]

forge = library('net/minecraftforge/forge/1.7.10-10.13.4.1614-1.7.10/*universal.jar')
client = library('com/mojang/minecraft/1.7.10/*client.jar')
asm = [library(f'org/ow2/asm/{name}/9.9/{name}-9.9.jar') for name in ('asm','asm-commons','asm-tree')]
libs = [library(path) for path in (
    'net/minecraft/launchwrapper/1.12/*.jar','com/google/guava/guava/17.0/*.jar',
    'io/netty/netty-all/4.0.10.Final/*.jar','org/lwjgl/lwjgl/lwjgl/2.9.4*/*nightly-20150209.jar',
    'org/apache/logging/log4j/log4j-api/2.0-beta9-fixed/*.jar','com/mojang/authlib/1.5.*/authlib-1.5.25.jar')]
api = build/'api.jar'
def classpath(files):
    return os.pathsep.join(map(str,files))
if not api.exists() or api.stat().st_mtime < max(p.stat().st_mtime for p in (Path('Srg.java'),forge,client,Path(__file__))):
    with zipfile.ZipFile(forge) as jar:
        data = lzma.decompress(jar.read('deobfuscation_data-1.7.10.lzma')).decode()
    classes = {}
    for line in data.splitlines():
        fields = line.split()
        if fields[0]=='CL:':
            classes[fields[1]]=[' '.join(fields[1:3])]
        elif fields[0] in ('FD:','MD:'):
            owner,name=fields[1].rsplit('/',1)
            method = fields[0]=='MD:'
            target = fields[3 if method else 2].split('/')[-1]
            member = f'{name} {fields[2]} {target}' if method else f'{name} {target}'
            classes[owner].append('\t'+member)
    mapping = build/'mapping.tsrg'
    mapping.write_text('\n'.join(row for rows in classes.values() for row in rows),'utf8')
    run('javac','-proc:none','-cp',classpath(asm),'-d',build,'Srg.java')
    temp=api.with_suffix('.tmp')
    run('java','-cp',classpath([build,*asm]),'Srg',mapping,temp,client,forge)
    temp.replace(api)
cp=classpath([api,*libs,*asm])
(build/'classpath.txt').write_text(cp,'utf8')
import tempfile
with tempfile.TemporaryDirectory(dir=build) as folder:
    run('javac','-J-Duser.language=en','--release','8','-proc:none','-encoding','UTF-8','-Xmaxerrs','1500','-cp',cp,'-d',folder,*sorted(Path('src').glob('*.java')))
    target=build/'nfi-test.jar'
    run('jar','--create','--file',target,'--date=2020-01-01T00:00:00Z','--manifest','manifest.mf','-C',folder,'.','-C','resources','.')
    print('Built',target)