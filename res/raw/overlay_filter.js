(function () {
    if (!document.head || document.getElementById('bingr-ad-style')) return;
    const style = document.createElement('style');
    style.id = 'bingr-ad-style';
    style.textContent = 'ins.adsbygoogle,[data-ad-slot],.ad-banner,.ad-container,.ad-overlay,' +
        '.ad-placement,.ad-slot,.popup-ad,.advertisement,iframe[id^=google_ads_iframe],' +
        '[id^=div-gpt-ad]{display:none!important}';
    document.head.appendChild(style);

    if (!/(^|\.)hdplay4u\.tv$/i.test(location.hostname)) return;
    const promotion = /gates of olympus|big win alert|hit the reels|cash(?:ed)? out \$|free spins|casino bonus|jackpot alert/i;
    const action = /play\s*now|claim\s*(?:now|bonus)|spin\s*now/i;

    function inspect(element) {
        // Stop at the smallest matching card, before reaching the catalogue or player.
        for (let depth = 0; element && element !== document.body && depth < 8; depth++) {
            if (element.matches('main,html,video,script,style,nav,[role=main]')) return;
            const text = element.textContent;
            if (text.length > 600 || element.querySelector('video,audio')) return;
            if (promotion.test(text) && action.test(text)) {
                element.style.setProperty('display', 'none', 'important');
                return;
            }
            element = element.parentElement;
        }
    }

    function scan(node) {
        if (node.nodeType === Node.TEXT_NODE) {
            inspect(node.parentElement);
            return;
        }
        if (node.nodeType !== Node.ELEMENT_NODE) return;
        const walker = document.createTreeWalker(node, NodeFilter.SHOW_TEXT);
        while (walker.nextNode()) {
            const leaf = walker.currentNode;
            if (action.test(leaf.data) || promotion.test(leaf.data)) inspect(leaf.parentElement);
        }
        if (node !== document.body && node.childElementCount === 0) inspect(node);
    }

    scan(document.body);
    new MutationObserver(records => {
        for (const record of records) {
            if (record.type === 'characterData') scan(record.target);
            else record.addedNodes.forEach(scan);
        }
    }).observe(document.documentElement, { childList: true, subtree: true, characterData: true });
})();
