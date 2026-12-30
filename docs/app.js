const demoChat = document.getElementById('demo-chat');
const demoOrb = document.getElementById('demo-orb');
const demoStatus = document.getElementById('demo-status');
const chips = document.querySelectorAll('.chip[data-cmd]');

function getReply(command) {
  const c = command.trim();
  if (c.includes('الساعة')) {
    const now = new Date();
    const h = now.getHours();
    const m = String(now.getMinutes()).padStart(2, '0');
    const h12 = h % 12 || 12;
    const period = h >= 12 ? 'مساءً' : 'صباحاً';
    return `الساعة هلأ ${h12}:${m} ${period}.`;
  }
  if (c.includes('وقت') || c.includes('مؤقت')) {
    return 'تم! شغّلت مؤقّت النظام لمدة 5 دقائق.';
  }
  if (c.includes('الفلاش')) {
    return c.includes('طفي') ? 'تم، طفّيت الفلاش.' : 'تم، شغّلت الفلاش فوراً.';
  }
  if (c.includes('البطارية')) {
    return 'البطارية حالياً 84% ومش موصول بالشاحن.';
  }
  if (c.includes('يوتيوب')) {
    return 'فتحت لك تطبيق يوتيوب.';
  }
  if (c.includes('صامت')) {
    return 'تمام، حطيت الموبايل على الوضع الصامت.';
  }
  if (c.includes('لقطة شاشة') || c.includes('سكرين')) {
    return 'أخذت لقطة شاشة وحفظتها بالمعرض.';
  }
  return 'أمر جاهز على تطبيق أندرويد! نزّل الـ APK لتجرّبه بتحكم حقيقي.';
}

function appendBubble(text, who) {
  const div = document.createElement('div');
  div.className = `bubble ${who === 'user' ? 'bubble-user' : 'bubble-bot'}`;
  div.textContent = text;
  demoChat.appendChild(div);
  demoChat.scrollTop = demoChat.scrollHeight;
}

function speakArabic(text) {
  if ('speechSynthesis' in window) {
    window.speechSynthesis.cancel();
    const u = new SpeechSynthesisUtterance(text);
    u.lang = 'ar-JO';
    u.rate = 1.02;
    window.speechSynthesis.speak(u);
  }
}

function simulateCommand(cmd) {
  appendBubble(cmd, 'user');
  demoStatus.textContent = 'جاري تنفيذ الأمر…';
  setTimeout(() => {
    const reply = getReply(cmd);
    appendBubble(reply, 'bot');
    demoStatus.textContent = 'جرّب أمر ثاني أو اضغط المايك';
    speakArabic(reply);
  }, 320);
}

chips.forEach((chip) => {
  chip.addEventListener('click', () => simulateCommand(chip.dataset.cmd));
});

const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition;

demoOrb.addEventListener('click', () => {
  if (!SpeechRecognition) {
    simulateCommand('كم الساعة؟');
    return;
  }

  const recog = new SpeechRecognition();
  recog.lang = 'ar-JO';
  recog.interimResults = false;
  recog.maxAlternatives = 1;

  demoOrb.classList.add('listening');
  demoStatus.textContent = 'سامعك… احكي أمرك بالعربي';

  recog.onresult = (event) => {
    const transcript = event.results[0][0].transcript;
    simulateCommand(transcript);
  };

  recog.onerror = () => {
    demoStatus.textContent = 'اضغط أحد الأزرار تحت لتجربة فورية';
  };

  recog.onend = () => {
    demoOrb.classList.remove('listening');
  };

  recog.start();
});
