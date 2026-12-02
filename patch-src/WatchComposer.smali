.class public final LWatchComposer;
.super Ljava/lang/Object;
.implements Lgl3;

.field public static final state:La06;
.field public static final toggle:LWatchComposer;

.method static constructor <clinit>()V
    .locals 1
    sget-object v0, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;
    invoke-static {v0}, Lix4;->s1(Ljava/lang/Object;)Lik6;
    move-result-object v0
    sput-object v0, LWatchComposer;->state:La06;
    new-instance v0, LWatchComposer;
    invoke-direct {v0}, LWatchComposer;-><init>()V
    sput-object v0, LWatchComposer;->toggle:LWatchComposer;
    return-void
.end method

.method public constructor <init>()V
    .locals 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V
    return-void
.end method

.method public t()Ljava/lang/Object;
    .locals 2
    sget-object v0, LWatchComposer;->state:La06;
    invoke-interface {v0}, La06;->getValue()Ljava/lang/Object;
    move-result-object v1
    check-cast v1, Ljava/lang/Boolean;
    invoke-virtual {v1}, Ljava/lang/Boolean;->booleanValue()Z
    move-result v1
    xor-int/lit8 v1, v1, 0x1
    invoke-static {v1}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;
    move-result-object v1
    invoke-interface {v0, v1}, La06;->setValue(Ljava/lang/Object;)V
    sget-object v0, Le49;->a:Le49;
    return-object v0
.end method

.method public static collapsed()Z
    .locals 1
    sget-object v0, LWatchComposer;->state:La06;
    invoke-interface {v0}, La06;->getValue()Ljava/lang/Object;
    move-result-object v0
    check-cast v0, Ljava/lang/Boolean;
    invoke-virtual {v0}, Ljava/lang/Boolean;->booleanValue()Z
    move-result v0
    return v0
.end method

.method public static button(Leo3;)V
    .locals 13
    sget-object v0, LWatchComposer;->toggle:LWatchComposer;
    sget-object v1, Lxv5;->a:Lxv5;
    const/4 v2, 0x0
    const/4 v3, 0x0
    const/4 v4, 0x0
    const/high16 v5, 0x41c00000
    const/4 v6, 0x0
    invoke-static/range {v1 .. v6}, Lhf4;->G(Law5;FFFFI)Law5;
    move-result-object v1
    const/high16 v2, 0x42c00000
    const/high16 v3, 0x42100000
    invoke-static {v1, v2, v3}, Lv58;->n(Law5;FF)Law5;
    move-result-object v1
    invoke-static {}, LWatchComposer;->collapsed()Z
    move-result v2
    if-eqz v2, :expanded
    const-string v2, "输入消息"
    goto :label
    :expanded
    const-string v2, "收起输入区"
    :label
    new-instance v9, Le71;
    const/4 v3, 0x6
    invoke-direct {v9, v2, v3}, Le71;-><init>(Ljava/lang/String;I)V
    const v2, 0x61771234
    invoke-static {v2, v9, p0}, Lhf4;->I(ILdm3;Leo3;)Lzy1;
    move-result-object v9
    const/4 v2, 0x1
    const/4 v3, 0x0
    const/4 v4, 0x0
    const/4 v5, 0x0
    const/4 v6, 0x0
    const/4 v7, 0x0
    const/4 v8, 0x0
    move-object v10, p0
    const/4 v11, 0x0
    const/16 v12, 0x1fc
    invoke-static/range {v0 .. v12}, Lc66;->d(Lgl3;Law5;ZLqx7;Lwt;Lgs8;Lyh6;Lai0;Lzy5;Lvl3;Leo3;II)V
    return-void
.end method

.method public static startActions(Leo3;)V
    .locals 5
    const v0, 0x61773001
    invoke-virtual {p0, v0}, Leo3;->g0(I)V
    sget-object v0, Lnp9;->a:Ll9a;
    sget-object v1, Ll9a;->m:Lag0;
    const/4 v2, 0x0
    invoke-static {v0, v1, p0, v2}, Lwh7;->a(Lsx;Li9;Leo3;I)Lxh7;
    move-result-object v0
    invoke-static {p0}, Ld66;->D(Leo3;)I
    move-result v1
    invoke-virtual {p0}, Leo3;->l()Lsn6;
    move-result-object v2
    sget-object v3, Lxv5;->a:Lxv5;
    invoke-static {p0, v3}, Lr09;->Z(Leo3;Law5;)Law5;
    move-result-object v3
    invoke-virtual {p0}, Leo3;->k0()V
    iget-boolean v4, p0, Leo3;->S:Z
    if-eqz v4, :reuse
    sget-object v4, Lg12;->b:Li22;
    invoke-virtual {p0, v4}, Leo3;->k(Lgl3;)V
    goto :apply
    :reuse
    invoke-virtual {p0}, Leo3;->t0()V
    :apply
    sget-object v4, Lg12;->f:Lxh;
    invoke-static {v4, p0, v0}, Lvv4;->F(Lvl3;Leo3;Ljava/lang/Object;)V
    sget-object v4, Lg12;->e:Lxh;
    invoke-static {v4, p0, v2}, Lvv4;->F(Lvl3;Leo3;Ljava/lang/Object;)V
    invoke-static {v1}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;
    move-result-object v1
    sget-object v4, Lg12;->g:Lxh;
    invoke-static {v4, p0, v1}, Lvv4;->F(Lvl3;Leo3;Ljava/lang/Object;)V
    sget-object v4, Lg12;->h:Lp6;
    invoke-static {p0, v4}, Lvv4;->D(Leo3;Lrl3;)V
    sget-object v4, Lg12;->d:Lxh;
    invoke-static {v4, p0, v3}, Lvv4;->F(Lvl3;Leo3;Ljava/lang/Object;)V
    return-void
.end method

.method public static endActions(Leo3;)V
    .locals 1
    const/4 v0, 0x1
    invoke-virtual {p0, v0}, Leo3;->q(Z)V
    const/4 v0, 0x0
    invoke-virtual {p0, v0}, Leo3;->q(Z)V
    return-void
.end method
