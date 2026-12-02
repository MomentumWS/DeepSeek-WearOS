.class public final LWatchText;
.super Ljava/lang/Object;

.method public static fit(Lgs8;)Lgs8;
    .locals 19
    move-object/from16 v0, p0
    if-eqz v0, :done
    invoke-static {}, Lcom/deepseek/chat/watch/CircleSafeArea;->enabled()Z
    move-result v1
    if-eqz v1, :done
    iget-object v1, v0, Lgs8;->a:Lga8;
    iget-wide v2, v1, Lga8;->b:J
    invoke-static {v2, v3}, Lns8;->b(J)J
    move-result-wide v4
    const-wide v6, 0x100000000L
    cmp-long v1, v4, v6
    if-nez v1, :done
    invoke-static {v2, v3}, Lns8;->c(J)F
    move-result v1
    const/high16 v2, 0x41500000
    cmpl-float v1, v1, v2
    if-lez v1, :done
    const/16 v1, 0xd
    invoke-static {v1}, Lyy4;->C(I)J
    move-result-wide v3
    const/16 v1, 0x12
    invoke-static {v1}, Lyy4;->C(I)J
    move-result-wide v13
    const-wide/16 v1, 0x0
    const/4 v5, 0x0
    const/4 v6, 0x0
    const/4 v7, 0x0
    const-wide/16 v8, 0x0
    const/4 v10, 0x0
    const/4 v11, 0x0
    const/4 v12, 0x0
    const/4 v15, 0x0
    const/16 v16, 0x0
    const v17, 0xfdfffd
    invoke-static/range {v0 .. v17}, Lgs8;->f(Lgs8;JJLqf3;Lof3;Lzd3;JLro8;IIJLl65;II)Lgs8;
    move-result-object v0
    :done
    return-object v0
.end method
