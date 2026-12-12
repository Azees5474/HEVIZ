(() => {
  const screenData = {
    home: {
      eyebrow: 'Made for your VYBE',
      title: 'Home',
      description: 'Personalized discovery with Quick Picks, mixes and recommendations based on your listening.'
    },
    search: {
      eyebrow: 'Fast discovery',
      title: 'Search',
      description: 'Find songs, albums, artists and releases quickly with a clean Material 3 discovery experience.'
    },
    player: {
      eyebrow: 'Synced playback',
      title: 'Player',
      description: 'Immersive playback with synced lyrics, queue controls and a focused now-playing experience.'
    }
  };

  const heroStage = document.querySelector('.hero-stage');
  const phoneButtons = Array.from(document.querySelectorAll('.phone-button'));
  const screenEyebrow = document.getElementById('screenEyebrow');
  const screenTitle = document.getElementById('screenTitle');
  const screenDescription = document.getElementById('screenDescription');

  function setActiveScreen(id) {
    if (!heroStage || !screenData[id]) return;
    heroStage.dataset.active = id;
    phoneButtons.forEach((button) => {
      const active = button.dataset.screenId === id;
      button.setAttribute('aria-pressed', String(active));
    });
    if (screenEyebrow) screenEyebrow.textContent = screenData[id].eyebrow;
    if (screenTitle) screenTitle.textContent = screenData[id].title;
    if (screenDescription) screenDescription.textContent = screenData[id].description;
  }

  if (heroStage && phoneButtons.length) {
    setActiveScreen('search');
    phoneButtons.forEach((button) => {
      button.addEventListener('mouseenter', () => {
        if (window.matchMedia('(hover: hover)').matches) setActiveScreen(button.dataset.screenId);
      });
      button.addEventListener('focus', () => setActiveScreen(button.dataset.screenId));
      button.addEventListener('click', () => setActiveScreen(button.dataset.screenId));
    });
  }
})();
