@echo off
rem Компиляция самораспаковывающегося лаунчера MicroRim (csc .NET Framework)
cd /d "%~dp0..\.."
C:\Windows\Microsoft.NET\Framework64\v4.0.30319\csc.exe /nologo /target:winexe /optimize+ /resource:build\sfxzip\microrim.zip,microrim.zip /r:System.IO.Compression.dll /r:System.IO.Compression.FileSystem.dll /out:build\MicroRim.exe gradle\sfx\Sfx.cs
exit /b %errorlevel%
