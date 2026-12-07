// Auto-submit the hidden form that forwards the verified credentials to OAS.
// External file (not inline) because the CSP forbids inline scripts.
(function () {
    var form = document.getElementById('oasForm');
    if (form) {
        form.submit();
    }
})();
