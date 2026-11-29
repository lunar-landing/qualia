$cmd = 'cmd.exe /c ""D:\env\jdk-17\bin\java.exe" -Dfile.encoding=UTF-8 -jar "D:\Projects\qualia-code-master\qualia-code\target\qualia-code-0.2.0.jar" > "D:\Projects\qualia-code-master\.qualia-web.log" 2>&1"'
$r = Invoke-CimMethod -ClassName Win32_Process -MethodName Create -Arguments @{ CommandLine = $cmd }
"ProcessId=$($r.ProcessId) ReturnCode=$($r.ReturnValue)"
