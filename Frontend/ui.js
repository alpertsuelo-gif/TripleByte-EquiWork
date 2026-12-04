(() => {
  function notify(message, type = "info", duration = 5000) {
    let stack = document.querySelector(".equiwork-toast-stack");
    if (!stack) {
      stack = document.createElement("div");
      stack.className = "equiwork-toast-stack";
      stack.setAttribute("aria-live", type === "error" ? "assertive" : "polite");
      stack.setAttribute("aria-relevant", "additions");
      document.body.appendChild(stack);
    }

    const toast = document.createElement("div");
    toast.className = "equiwork-toast";
    toast.dataset.type = type;
    toast.setAttribute("role", type === "error" ? "alert" : "status");
    toast.textContent = String(message || "Something went wrong. Please try again.");
    stack.appendChild(toast);
    window.setTimeout(() => {
      toast.remove();
      if (!stack.childElementCount) stack.remove();
    }, duration);
  }

  window.EquiWorkUI = { notify };
})();
