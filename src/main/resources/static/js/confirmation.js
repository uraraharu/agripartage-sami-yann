// Demande confirmation avant l'envoi de tout formulaire portant data-confirmation (tâche S4, compatible CSP).
document.addEventListener("submit", function (evenement) {
    var formulaire = evenement.target;
    if (!(formulaire instanceof HTMLFormElement)) {
        return;
    }
    var message = formulaire.dataset.confirmation;
    if (message && !window.confirm(message)) {
        evenement.preventDefault();
    }
});
