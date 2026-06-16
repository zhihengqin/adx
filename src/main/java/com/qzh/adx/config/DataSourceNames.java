package com.qzh.adx.config;

public final class DataSourceNames {

    /**
     * ADX 本地库（adx_material / adx_drama 等）
     */
    public static final String ADX = "adx";

    /**
     * NiKa 库（short_dramas_ranking 等，与 nika-oceanengine 同库）
     */
    public static final String NIKA = "nika";

    /**
     * DataSourceNames类的私有构造方法
     * 这个构造方法是私有的，目的是防止外部代码创建DataSourceNames类的实例
     * 这种设计通常用于实现工具类或单例模式，确保该类只能通过静态方法访问其功能
     */
    private DataSourceNames() {
        // 空的构造方法体，因为不需要执行任何初始化操作
    }
}
