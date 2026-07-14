$src = "D:\灵山景区\main"
$dst = "C:\Users\huiyao\IdeaProjects\scenic_project\src\main\resources\static"
$tgt = "C:\Users\huiyao\IdeaProjects\scenic_project\target\classes\static"

Write-Host "正在复制景点页面..." -ForegroundColor Cyan
Copy-Item "$src\spots\*.html" "$dst\spots\" -Force -ErrorAction SilentlyContinue
Copy-Item "$src\spots\*.html" "$tgt\spots\" -Force -ErrorAction SilentlyContinue

Write-Host "正在复制图片..." -ForegroundColor Cyan
Copy-Item "$src\images\*.jpeg" "$dst\images\" -Force -ErrorAction SilentlyContinue
Copy-Item "$src\images\*.jpeg" "$tgt\images\" -Force -ErrorAction SilentlyContinue

Write-Host "正在复制JS依赖..." -ForegroundColor Cyan
Copy-Item "$src\js\*.js" "$dst\js\" -Force -ErrorAction SilentlyContinue
Copy-Item "$src\js\*.js" "$tgt\js\" -Force -ErrorAction SilentlyContinue

Write-Host "正在复制数字人主JS..." -ForegroundColor Cyan
Copy-Item "$src\live2d-character.js" "$dst\" -Force -ErrorAction SilentlyContinue
Copy-Item "$src\chat.js" "$dst\" -Force -ErrorAction SilentlyContinue
Copy-Item "$src\live2d-character.js" "$tgt\" -Force -ErrorAction SilentlyContinue
Copy-Item "$src\chat.js" "$tgt\" -Force -ErrorAction SilentlyContinue

Write-Host "全部完成！" -ForegroundColor Green
Read-Host "按回车退出"
