#!/system/bin/sh
# SIM Shield 一键自检 —— 在手机上用 root 跑：su -c "sh verify.sh"
# 或在电脑上：adb push verify.sh /data/local/tmp/ && adb shell su -c "sh /data/local/tmp/verify.sh"

PKG=com.lonix.simshield
TT=com.ss.android.ugc.trill

echo "======== SIM Shield 自检 ========"
echo
echo "1) 模块是否安装"
pm list packages | grep -q $PKG && echo "   OK  $PKG 已安装" || echo "   FAIL 未安装"

echo
echo "2) 服务端注册/启用状态（读 LSPosed 配置库）"
TMP=/data/local/tmp/_ss_check
rm -rf $TMP && mkdir -p $TMP
cp /data/adb/lspd/config/modules_config.db* $TMP/ 2>/dev/null
if [ -f $TMP/modules_config.db ]; then
  echo "   配置库已复制到 $TMP"
  echo "   （用 LSPosed 管理器确认：已启用 + 作用域只有 TikTok）"
else
  echo "   WARN 没能读取配置库（不影响使用，用管理器手看即可）"
fi

echo
echo "3) 模块日志（重启 + 打开过 TikTok 后才有）"
grep -i simshield /data/adb/lspd/log/*.log 2>/dev/null | tail -5
if [ $? -ne 0 ]; then
  echo "   暂无记录：可能还没重启，或 TikTok 没启动过"
fi

echo
echo "4) TikTok 进程是否被注入"
PID=$(pidof $TT)
if [ -n "$PID" ]; then
  echo "   TikTok pid=$PID"
  N=$(grep -c -i zygisk_lsposed /proc/$PID/maps 2>/dev/null)
  echo "   zygisk_lsposed 映射数=$N（>0 表示框架已注入）"
else
  echo "   TikTok 未运行"
fi

echo
echo "5) 当前模式"
if [ -f /data/adb/simshield/mode ]; then
  echo "   $(cat /data/adb/simshield/mode)"
else
  echo "   kr（默认，文件不存在）"
fi

echo
echo "6) 白名单外的包应当是零影响"
echo "   可自行抽查：支付宝 / 微信 / 银行 / 运营商 App 是否正常"
echo
echo "======== 自检结束 ========"
