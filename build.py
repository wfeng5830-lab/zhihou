"""Build a signed, non-debuggable native APK with local Android SDK Build Tools. No network."""
import sys,os,subprocess,shutil,zipfile,secrets
from pathlib import Path
base=Path(__file__).resolve().parent
main=base/'app/src/main'
out=base/'build'
out.mkdir(exist_ok=True)
sdk=Path(os.environ['ANDROID_HOME'])
bt=sdk/'build-tools'/'35.0.0'
android=sdk/'platforms/android-35/android.jar'
if not str(android).isascii():
    shutil.copy2(android,out/'android.jar')
    android=out/'android.jar'
jdk=Path(os.environ['JAVA_HOME'])/'bin'
os.environ['PATH']=str(jdk)+os.pathsep+os.environ['PATH']
def run(*args,**kwargs):
    subprocess.run(list(map(str,args)),check=True,cwd=base,**kwargs)
def jar(name,*args):run(jdk/'java.exe','-jar',bt/'lib'/(name+'.jar'),*args)
run(sys.executable,'-X','utf8','tools/catalog.py')
run(bt/'aapt2.exe','compile','--dir',main/'res','-o',out/'res.zip')
run(bt/'aapt2.exe','link','-I',android,'--manifest',main/'AndroidManifest.xml','--java',out/'gen','-A',main/'assets','-o',out/'res.apk',out/'res.zip')
classes=out/'classes'
classes.mkdir(exist_ok=True)
java=list((main/'java').rglob('*.java'))+list((out/'gen').rglob('R.java'))
run(jdk/'javac.exe','-encoding','UTF-8','-source','8','-target','8','-Xlint:-options','-bootclasspath',str(android)+os.pathsep+str(bt/'core-lambda-stubs.jar'),'-d',classes,*java)
with zipfile.ZipFile(out/'bytecode.jar','w') as z:
    for p in classes.rglob('*.class'):z.write(p,p.relative_to(classes).as_posix())
run(jdk/'java.exe','-cp',bt/'lib/d8.jar','com.android.tools.r8.D8','--release','--min-api','26','--lib',android,'--output',out,out/'bytecode.jar')
with zipfile.ZipFile(out/'res.apk','a') as z:z.write(out/'classes.dex','classes.dex')
run(bt/'zipalign.exe','-f','4',out/'res.apk',out/'aligned.apk')
key=base/'.signing'
key.mkdir(exist_ok=True)
ks=key/'private.p12'
pwd=key/'local-pass.txt'
if not ks.exists():
    secret=secrets.token_urlsafe(30)
    pwd.write_text(secret,'ascii')
    os.environ['ZH_SIGN']=secret
    run(jdk/'keytool.exe','-genkeypair','-keystore',ks,'-storepass:env','ZH_SIGN','-alias','zhihou','-keyalg','RSA','-keysize','3072','-validity','11000','-dname','CN=Zhihou Local')
apk=base/'Zhihou-1.0.apk'
jar('apksigner','sign','--ks',ks,'--ks-pass','file:'+str(pwd),'--out',apk,out/'aligned.apk')
jar('apksigner','verify','--verbose',apk)
print(apk,apk.stat().st_size,'bytes')

