@echo off
echo 开始复制景点文件...
echo.

xcopy "D:\灵山景区\main\spots\*.html" "C:\Users\huiyao\IdeaProjects\scenic_project\src\main\resources\static\spots\" /Y
xcopy "D:\灵山景区\main\images\*.jpeg" "C:\Users\huiyao\IdeaProjects\scenic_project\src\main\resources\static\images\" /Y
xcopy "D:\灵山景区\main\js\*.js" "C:\Users\huiyao\IdeaProjects\scenic_project\src\main\resources\static\js\" /Y
copy "D:\灵山景区\main\live2d-character.js" "C:\Users\huiyao\IdeaProjects\scenic_project\src\main\resources\static\" /Y
copy "D:\灵山景区\main\chat.js" "C:\Users\huiyao\IdeaProjects\scenic_project\src\main\resources\static\" /Y

xcopy "C:\Users\huiyao\IdeaProjects\scenic_project\src\main\resources\static\spots\*.html" "C:\Users\huiyao\IdeaProjects\scenic_project\target\classes\static\spots\" /Y
xcopy "C:\Users\huiyao\IdeaProjects\scenic_project\src\main\resources\static\images\*.jpeg" "C:\Users\huiyao\IdeaProjects\scenic_project\target\classes\static\images\" /Y
xcopy "C:\Users\huiyao\IdeaProjects\scenic_project\src\main\resources\static\js\*.js" "C:\Users\huiyao\IdeaProjects\scenic_project\target\classes\static\js\" /Y
copy "C:\Users\huiyao\IdeaProjects\scenic_project\src\main\resources\static\live2d-character.js" "C:\Users\huiyao\IdeaProjects\scenic_project\target\classes\static\" /Y
copy "C:\Users\huiyao\IdeaProjects\scenic_project\src\main\resources\static\chat.js" "C:\Users\huiyao\IdeaProjects\scenic_project\target\classes\static\" /Y

echo.
echo 全部完成！
pause
