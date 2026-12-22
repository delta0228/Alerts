@echo off
chcp 65001 >nul
title STOCKY PC (Glacial Nordic)
cd /d "%~dp0"
echo Starting STOCKY PC Web Dashboard (http://127.0.0.1:8765)...
python pc\server.py
pause
