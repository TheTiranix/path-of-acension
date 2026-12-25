# saca de un level.dat las dimensiones que usan el generador tcorigenes:realm. sacardim.py entrada salida
import gzip,struct,sys
d=gzip.open(sys.argv[1]).read(); p=0
def rd(f):
    global p
    v=struct.unpack_from('>'+f,d,p)[0]; p+=struct.calcsize(f); return v
def st():
    global p
    n=rd('H'); v=d[p:p+n]; p+=n; return v
F={1:'b',2:'h',3:'i',4:'q',5:'f',6:'d'}
def val(t):
    global p
    if t in F: return rd(F[t])
    if t==8: return st()
    if t in (7,11,12):
        n=rd('i'); w=n*{7:1,11:4,12:8}[t]; v=d[p:p+w]; p+=w; return (n,v)
    if t==9: k=rd('b'); n=rd('i'); return (k,[val(k) for _ in range(n)])
    o=[]
    while (k:=rd('b')): name=st(); o.append((k,name,val(k)))
    return o
def out(t,v):
    if t in F: return struct.pack('>'+F[t],v)
    if t==8: return struct.pack('>H',len(v))+v
    if t in (7,11,12): return struct.pack('>i',v[0])+v[1]
    if t==9: return struct.pack('>bi',v[0],len(v[1]))+b''.join(out(v[0],x) for x in v[1])
    return b''.join(struct.pack('>bH',k,len(n))+n+out(k,x) for k,n,x in v)+b'\0'
k=rd('b'); n=st(); root=val(k); assert p==len(d)
assert struct.pack('>bH',k,len(n))+n+out(k,root)==d,'no lo se escribir igual'
g=lambda c,x: next(v for _,m,v in c if m==x)
dims=g(g(g(root,b'Data'),b'WorldGenSettings'),b'dimensions'); gone=[e for e in dims if e[1] in (b'tcorigenes:tidal_ossuary',b'tcorigenes:synthetic_wasteland',b'tcorigenes:luna',b'tcorigenes:ashen_realm')]
for e in gone: dims.remove(e)
gzip.open(sys.argv[2],'wb').write(struct.pack('>bH',k,len(n))+n+out(k,root)); print('sacadas',[e[1].decode() for e in gone],'quedan',len(dims))
