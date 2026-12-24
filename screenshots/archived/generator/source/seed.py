"""seed.py OUTDIR scene theme -> writes the two DataStore files for a scene."""
import json,sys,random,os
out,scene,theme=sys.argv[1:4]
def vi(n):
    b=b''
    while True:
        c=n&127;n>>=7
        if n: b+=bytes([c|128])
        else: return b+bytes([c])
def ld(f,b): return vi(f<<3|2)+vi(len(b))+b
def pb(d):
    o=b''
    for k,v in d.items():
        val=(vi(1<<3)+vi(int(v))) if isinstance(v,bool) else ld(5,v.encode())
        o+=ld(1,ld(1,k.encode())+ld(2,val))
    return o
S=['Spade','Heart','Club','Diamond'];R=['King','Queen','Jack','Ten','Nine','Eight','Seven','Six','Five','Four','Three','Two','Ace']
def deck(jokers=('TRexArms','Viking','BeLikeBilly','Photographer')):
    c=[{'suit':s,'rank':r} for s in S for r in R]+[{'suit':'Joker','rank':'Joker','jokerId':j} for j in jokers]
    random.Random(7).shuffle(c); return c
C=deck()
def idx(s,r): return next(i for i,c in enumerate(C) if c['suit']==s and (c['rank']==r or c.get('jokerId')==r))
def place(s,r,pos):
    i=idx(s,r); C[i],C[pos]=C[pos],C[i]
pos=int(os.environ.get('POS','32'))
def opened(s,r,before=()):
    place(s,r,pos); p=[idx(*b) for b in before]; p=[x for x in p if x!=pos]
    return {'cards':C,'pulled':p+[pos],'isCardOpen':True}
early=[('Club','Seven'),('Heart','King'),('Diamond','Two'),('Spade','Five'),('Joker','Viking'),('Club','Ten'),('Heart','Nine')]
def mid(n,kings,jokers):
    ks=[idx(S[i],'King') for i in range(kings)]; js=[idx('Joker',j) for j in jokers]
    rest=[i for i,c in enumerate(C) if c['rank'] not in('King','Joker')]; random.Random(3).shuffle(rest)
    p=rest[:56-n-kings-len(js)]+ks+js; random.Random(5).shuffle(p); return {'cards':C,'pulled':p,'isCardOpen':False}
cards={'never':('Spade','Jack'),'chicks':('Heart','Six'),'mate':('Club','Eight'),'waterfall':('Spade','Ace'),'thumb':('Diamond','Four'),
 'question':('Diamond','Queen'),'heaven':('Heart','Seven'),'categories':('Club','Ten'),'snake':('Spade','Nine'),'dudes':('Diamond','Five'),
 'king':('Heart','King'),'trex':('Joker','TRexArms'),'viking':('Joker','Viking'),'billy':('Joker','BeLikeBilly'),'photo':('Joker','Photographer')}
if scene=='new': g={'cards':C,'pulled':[],'isCardOpen':False}
elif scene=='mid': g=mid(31,2,['TRexArms','BeLikeBilly'])
elif scene=='mid2': g=mid(42,2,['TRexArms','BeLikeBilly'])
elif scene=='late': g=mid(12,3,['TRexArms','BeLikeBilly','Viking'])
elif scene=='over': g=mid(9,4,['TRexArms','BeLikeBilly','Viking'])
elif scene=='lastking':
    m=mid(10,3,['TRexArms','BeLikeBilly','Viking']); 
    k=idx('Diamond','King')
    if pos in m['pulled']: m['pulled'].remove(pos)
    C[k],C[pos]=C[pos],C[k]; m['pulled']=[x for x in m['pulled'] if x!=pos and x!=k]+[pos]; m['isCardOpen']=True; g=m
elif scene=='custom': g=opened('Spade','Jack',early)
else: g=opened(*cards[scene],[e for e in early if e!=cards[scene]])
text=json.loads(os.environ.get('DECKS') or '["Friday Night","Beach House","Dance Off","Show us your best move. Worst dancer drinks!"]')
own=[{'id':'11111111-1111-4111-8111-111111111111','name':text[0],'ranks':{'Jack':{'emoji':'\U0001F57A','label':text[2],'description':text[3]},'Nine':{'id':'Rhyme'},'Five':{'id':'SwapCups'}},'jokers':{}},
     {'id':'22222222-2222-4222-8222-222222222222','name':text[1],'ranks':{'Four':{'id':'Floor'}},'jokers':{}}]
json_=lambda x:json.dumps(x,separators=(',',':'),ensure_ascii=False)
withdecks=os.environ.get('DECK','classic')
os.makedirs(out,exist_ok=True)
gd={'game':json_(g)}; pd={'hzYuGtNdgwJTBrCPspAP':theme}
dk={'decks':json_(own),'selectedDeck':own[0]['id'] if withdecks=='own' else withdecks}
(gd if True else pd).update(dk)
open(out+'/kingscup.game_data_store.preferences_pb','wb').write(pb(gd)); open(out+'/kingscup.preferences_data_store.preferences_pb','wb').write(pb(pd))
