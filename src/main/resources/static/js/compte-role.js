// Nouveau compte : ne propose que les rôles possibles pour le titulaire choisi, et présélectionne le premier.
// Sans JavaScript, les rôles restent tous visibles, rangés par type de titulaire : l'API refuse les autres.
(function () {
    var titulaire = document.getElementById("titulaire");
    var role = document.getElementById("role");
    if (!titulaire || !role) {
        return;
    }

    function adapterRoles() {
        var type = titulaire.value.split(":")[0];
        var permis = null;
        role.querySelectorAll("optgroup[data-titulaire]").forEach(function (groupe) {
            var correspond = groupe.dataset.titulaire === type;
            groupe.disabled = !correspond;
            groupe.hidden = !correspond;
            if (correspond) {
                permis = groupe;
            }
        });
        if (!permis) {
            role.value = "";
        } else if (!permis.contains(role.selectedOptions[0] || null)) {
            role.value = permis.querySelector("option").value;
        }
    }

    titulaire.addEventListener("change", adapterRoles);
    adapterRoles();
})();
