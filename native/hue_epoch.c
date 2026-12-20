/* Read-only NDK API since 26. The Java entry point accepts only these three IDs. */
typedef struct prop_info prop_info;
extern const prop_info *__system_property_find(const char *);
extern void __system_property_read_callback(const prop_info *, void (*)(void *,const char *,const char *,unsigned), void *);
static void read_value(void *dst,const char *name,const char *value,unsigned serial) {
    (void)name;
    int state=0;
    if(__builtin_strcmp(value,"true")==0)state=1;
    else if(__builtin_strcmp(value,"false")==0)state=2;
    if(state) *(long long *)dst=((long long)serial<<2)|state;
}
__attribute__((visibility("default")))
long long Java_local_tv_hue_HueEpoch_sample(void *env,void *cls,int index){
    (void)env; (void)cls;
    const char *names[]={"odm.tpv.sys.HueService","odm.tpv.sys.ALHueWizard","odm.tpv.sys.HueIsActive"};
    if((unsigned)index>=sizeof(names)/sizeof(names[0]))return 0;
    const prop_info *p=__system_property_find(names[index]);
    long long value=0;
    if(p)__system_property_read_callback(p,read_value,&value);
    return value;
}
