import sys, os, time, json, pyarrow as pa, pyarrow.parquet as pq, pyarrow.fs as fs, pyarrow.compute as pc
from concurrent.futures import ThreadPoolExecutor
theme,typ,out=sys.argv[1:4]
px=os.environ.get('HTTPS_PROXY') or os.environ.get('https_proxy')
s3=fs.S3FileSystem(anonymous=True,region='us-west-2',proxy_options=px) if px else fs.S3FileSystem(anonymous=True,region='us-west-2')
base=f'overturemaps-us-west-2/release/2026-12-16.0/theme={theme}/type={typ}/'
B=(-115.186,36.070,-115.146,36.156); t=time.time()
fl=[f for f in s3.get_file_info(fs.FileSelector(base)) if f.path.endswith('.parquet')]; print(typ,len(fl),'archivos',sum(f.size for f in fl)/1e9,'GB',flush=True)
def rows(f):
    try:
        F=pq.ParquetFile(s3.open_input_file(f.path)); md=F.metadata; names=[md.schema.column(i).path for i in range(md.num_columns)]
        ix={n:names.index('bbox.'+n) for n in('xmin','xmax','ymin','ymax')}; gs=[]
        for g in range(md.num_row_groups):
            r=md.row_group(g); S={n:r.column(i).statistics for n,i in ix.items()}
            if S['xmin'].min<=B[2] and S['xmax'].max>=B[0] and S['ymin'].min<=B[3] and S['ymax'].max>=B[1]: gs.append(g)
        o=[]
        for g in gs:
            T=F.read_row_group(g); b=T['bbox'].combine_chunks(); fl=lambda n:pc.struct_field(b,n)
            m=pc.and_(pc.and_(pc.less_equal(fl('xmin'),B[2]),pc.greater_equal(fl('xmax'),B[0])),pc.and_(pc.less_equal(fl('ymin'),B[3]),pc.greater_equal(fl('ymax'),B[1])))
            T=T.filter(m); 
            if T.num_rows: o.append(T)
        return o
    except Exception as e: return str(e)[:200]
res=[]; bad=[]
with ThreadPoolExecutor(20) as ex:
    for r in ex.map(rows,fl):
        if isinstance(r,str): bad.append(r)
        else: res+=r
print(typ,'errores',len(bad),bad[:2]); T=pa.concat_tables(res,promote_options='permissive'); pq.write_table(T,out); print(typ,T.num_rows,round(time.time()-t),'s',T.column_names)
