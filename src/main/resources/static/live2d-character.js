(async function() {
  await new Promise(resolve => window.addEventListener('load', resolve));

  // 数字人：左下角完整显示 + 对嘴型说话
  try {
    document.querySelectorAll('#live2d, #live2d-container').forEach(e => e.remove());

    const container = document.createElement('div');
    container.style.cssText = `
      position: fixed;
      left: 10px;
      bottom: 0;
      width: 200px;
      height: 300px;
      z-index: 9999;
      pointer-events: auto;
    `;
    document.body.appendChild(container);

    const canvas = document.createElement('canvas');
    canvas.style.cssText = 'width:100%;height:100%;background:transparent;';
    container.appendChild(canvas);

    const app = new PIXI.Application({
      view: canvas,
      width: 200,
      height: 300,
      transparent: true,
      backgroundAlpha: 0
    });

    const model = await PIXI.live2d.Live2DModel.from('./models/kei_vowels_pro/kei_vowels_pro.model3.json', {
      autoInteract: true,
      autoFocus: true
    });
    app.stage.addChild(model);

    // 你的位置参数（完全不变）
    model.scale.set(0.15);
    model.x = 25;
    model.y = 160;

    // 开启交互
    model.interactive = true;
    model.buttonMode = true;

    // 🔥 点击数字人 → 调用独立的对话框 + 对嘴型说话
    model.on("pointerdown", () => {
      window.ChatDialog.open(); // 调用独立对话
      model.speak("./hahaha.wav", { volume:1, expression:8, resetExpression:true });
    });

    // 自适应
    window.addEventListener("resize", () => {
      app.renderer.resize(200,300);
      model.scale.set(0.15); model.x=25; model.y=160;
    });

  } catch (err) {
    console.error('数字人错误：', err);
  }
})();