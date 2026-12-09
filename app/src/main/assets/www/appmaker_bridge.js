(function() {
  window.AppMaker = window.AppMaker || {};
  
  var pricesMap = {};
  
  window.AppMaker.toast = function(msg) {
    if (window.AndroidBridge && window.AndroidBridge.showToast) window.AndroidBridge.showToast(String(msg));
    else alert(msg);
  };
  
  window.AppMaker.vibrate = function(ms) {
    if (window.AndroidBridge && window.AndroidBridge.vibrate) window.AndroidBridge.vibrate(parseInt(ms) || 50);
    else if (navigator.vibrate) navigator.vibrate(parseInt(ms) || 50);
  };
  
  window.AppMaker.share = function(title, text, url) {
    if (window.AndroidBridge && window.AndroidBridge.share) window.AndroidBridge.share(String(title), String(text), String(url || ""));
    else if (navigator.share) navigator.share({ title: title, text: text, url: url }).catch(function(){});
    else alert(title + "\n" + text + (url ? "\n" + url : ""));
  };
  
  window.AppMaker.showInterstitial = function() {
    if (window.AndroidBridge && window.AndroidBridge.showInterstitialAd) window.AndroidBridge.showInterstitialAd();
  };
  
  window.AppMaker.showRewarded = function() {
    if (window.AndroidBridge && window.AndroidBridge.showRewardedAd) window.AndroidBridge.showRewardedAd();
  };
  
  window.AppMaker.exit = function() {
    if (window.AndroidBridge && window.AndroidBridge.exitApp) window.AndroidBridge.exitApp();
  };

  window.AppMaker.testBridgeIntegrity = function() {
    var hasNativeBridge = !!(window.AndroidBridge);
    var methods = ['showToast', 'vibrate', 'share', 'buy', 'isPurchased', 'restorePurchases', 'showInterstitialAd', 'showRewardedAd'];
    var supported = [];
    var missing = [];

    methods.forEach(function(m) {
      if (hasNativeBridge && typeof window.AndroidBridge[m] === 'function') {
        supported.push(m);
      } else if (!hasNativeBridge) {
        supported.push(m + ' (محاكي)');
      } else {
        missing.push(m);
      }
    });

    return {
      status: missing.length === 0 ? 'safe' : 'compromised',
      isNative: hasNativeBridge,
      supportedMethods: supported,
      missingMethods: missing
    };
  };
  
  window.AppMaker.billing = {
    buy: function(productId) {
      if (window.AndroidBridge && window.AndroidBridge.buy) {
        window.AndroidBridge.buy(String(productId));
      } else {
        alert("💳 [محاكاة] جاري شراء: " + productId);
        localStorage.setItem("purchased_" + productId, "true");
        if (window.onPurchaseSuccess) window.onPurchaseSuccess(productId);
        window.AppMaker.billing.hidePaywall();
      }
    },
    isPurchased: function(productId) {
      if (window.AndroidBridge && window.AndroidBridge.isPurchased) {
        return window.AndroidBridge.isPurchased(String(productId));
      }
      return localStorage.getItem("purchased_" + productId) === "true";
    },
    restorePurchases: function() {
      if (window.AndroidBridge && window.AndroidBridge.restorePurchases) {
        window.AndroidBridge.restorePurchases();
      } else {
        alert("🔄 [محاكاة] تم استعادة المشتريات بنجاح!");
      }
    },
    _setPrice: function(pid, price) {
      pricesMap[pid] = price;
      var priceEl = document.querySelector('[data-paywall-price-for="' + pid + '"]');
      if (priceEl) priceEl.textContent = price;
    },
    showPaywall: function(options) {
      options = options || {};
      var cfg = window.APP_PAYWALL_CONFIG || {};
      var pid = options.productId || cfg.productId || "remove_ads";
      var title = options.title || cfg.title || "الترقية للنسخة الاحترافية ⭐";
      var subtitle = options.subtitle || cfg.subtitle || "افتح كافة مزايا التطبيق وتخلص من الإعلانات نهائياً";
      var rawFeatures = options.features || cfg.features || ["إزالة كافة الإعلانات نهائياً", "فتح كافة الأدوات المتقدمة", "تحديثات وأداء فائق ومستمر"];
      var features = Array.isArray(rawFeatures) ? rawFeatures : String(rawFeatures).split(",").map(function(s){ return s.trim(); }).filter(Boolean);
      var price = pricesMap[pid] || options.price || cfg.price || "";

      var modal = document.getElementById("appmaker-paywall-modal");
      if (!modal) {
        modal = document.createElement("div");
        modal.id = "appmaker-paywall-modal";
        modal.style.cssText = "position:fixed;inset:0;background:rgba(0,0,0,0.65);backdrop-filter:blur(6px);z-index:9999999;display:flex;align-items:flex-end;justify-content:center;opacity:0;pointer-events:none;transition:opacity 0.25s ease;direction:rtl;font-family:system-ui,-apple-system,sans-serif;";
        modal.innerHTML = 
          '<div id="appmaker-paywall-sheet" style="background:#ffffff;color:#1e293b;width:100%;max-width:480px;border-top-left-radius:24px;border-top-right-radius:24px;padding:24px;box-shadow:0 -10px 25px rgba(0,0,0,0.2);transform:translateY(100%);transition:transform 0.3s cubic-bezier(0.16,1,0.3,1);display:flex;flex-direction:column;max-height:90vh;overflow-y:auto;">' +
            '<div style="display:flex;align-items:center;justify-content:space-between;margin-bottom:12px;">' +
              '<div style="width:40px;height:40px;border-radius:12px;background:#eef2ff;color:#4f46e5;display:flex;align-items:center;justify-content:center;font-size:20px;">⭐</div>' +
              '<button type="button" id="appmaker-paywall-close" style="background:#f1f5f9;border:none;border-radius:50%;width:32px;height:32px;cursor:pointer;font-size:16px;color:#64748b;display:flex;align-items:center;justify-content:center;">✕</button>' +
            '</div>' +
            '<h3 id="appmaker-paywall-title" style="margin:0 0 4px;font-size:18px;font-weight:800;color:#0f172a;"></h3>' +
            '<p id="appmaker-paywall-sub" style="margin:0 0 16px;font-size:12px;color:#64748b;line-height:1.5;"></p>' +
            '<div id="appmaker-paywall-features" style="display:flex;flex-direction:column;gap:10px;margin-bottom:20px;"></div>' +
            '<button type="button" id="appmaker-paywall-btn" style="width:100%;background:#4f46e5;color:#ffffff;border:none;border-radius:14px;padding:14px;font-size:14px;font-weight:bold;cursor:pointer;box-shadow:0 4px 12px rgba(79,70,229,0.3);display:flex;align-items:center;justify-content:center;gap:6px;transition:background 0.2s;"></button>' +
            '<div style="display:flex;align-items:center;justify-content:space-between;margin-top:14px;padding-top:10px;border-top:1px solid #f1f5f9;font-size:11px;">' +
              '<button type="button" id="appmaker-paywall-restore" style="background:none;border:none;color:#64748b;cursor:pointer;text-decoration:underline;">استعادة المشتريات (Restore)</button>' +
              '<a href="privacy_policy.html" target="_blank" style="color:#94a3b8;text-decoration:none;">سياسة الخصوصية</a>' +
            '</div>' +
          '</div>';
        document.body.appendChild(modal);

        document.getElementById("appmaker-paywall-close").onclick = window.AppMaker.billing.hidePaywall;
        modal.onclick = function(e) { if (e.target === modal) window.AppMaker.billing.hidePaywall(); };
        document.getElementById("appmaker-paywall-restore").onclick = function() {
          window.AppMaker.billing.restorePurchases();
        };
      }

      document.getElementById("appmaker-paywall-title").textContent = title;
      document.getElementById("appmaker-paywall-sub").textContent = subtitle;

      var featBox = document.getElementById("appmaker-paywall-features");
      featBox.innerHTML = "";
      features.forEach(function(f) {
        var row = document.createElement("div");
        row.style.cssText = "display:flex;align-items:center;gap:8px;font-size:13px;font-weight:600;color:#334155;";
        row.innerHTML = '<span style="color:#10b981;font-size:16px;">✓</span><span>' + f + '</span>';
        featBox.appendChild(row);
      });

      var btn = document.getElementById("appmaker-paywall-btn");
      var btnText = '<span>ترقية الآن</span>';
      if (price) {
        btnText += ' <span style="opacity:0.85;font-weight:normal;" data-paywall-price-for="' + pid + '">(' + price + ')</span>';
      }
      btn.innerHTML = btnText;
      btn.onclick = function() {
        window.AppMaker.billing.buy(pid);
      };

      modal.style.pointerEvents = "auto";
      modal.style.opacity = "1";
      setTimeout(function() {
        var sheet = document.getElementById("appmaker-paywall-sheet");
        if (sheet) sheet.style.transform = "translateY(0)";
      }, 10);
    },
    hidePaywall: function() {
      var sheet = document.getElementById("appmaker-paywall-sheet");
      var modal = document.getElementById("appmaker-paywall-modal");
      if (sheet) sheet.style.transform = "translateY(100%)";
      if (modal) {
        modal.style.opacity = "0";
        setTimeout(function() { modal.style.pointerEvents = "none"; }, 250);
      }
    }
  };

  document.addEventListener("DOMContentLoaded", function() {
    document.addEventListener("click", function(e) {
      var buyBtn = e.target.closest("[data-buy]");
      if (buyBtn) {
        var pId = buyBtn.getAttribute("data-buy");
        if (pId) window.AppMaker.billing.buy(pId);
        return;
      }

      var paywallBtn = e.target.closest("[data-paywall]");
      if (paywallBtn) {
        var pid = paywallBtn.getAttribute("data-paywall") || paywallBtn.getAttribute("data-paywall-id") || "remove_ads";
        var title = paywallBtn.getAttribute("data-paywall-title");
        var subtitle = paywallBtn.getAttribute("data-paywall-subtitle");
        var features = paywallBtn.getAttribute("data-paywall-features");
        var price = paywallBtn.getAttribute("data-paywall-price");

        window.AppMaker.billing.showPaywall({
          productId: pid,
          title: title,
          subtitle: subtitle,
          features: features,
          price: price
        });
      }
    });
  });
})();