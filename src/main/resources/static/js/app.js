document.addEventListener('DOMContentLoaded', () => {
    const busca = document.querySelector('#busca');
    const linhas = document.querySelectorAll('#tabelaAvioes tr');

    if (busca) {
        busca.addEventListener('input', (evento) => {
            const termo = evento.target.value.toLowerCase().trim();
            linhas.forEach((linha) => {
                linha.hidden = !linha.textContent.toLowerCase().includes(termo);
            });
        });
    }

    const matricula = document.querySelector('#matricula');
    if (matricula) {
        matricula.addEventListener('input', () => {
            matricula.value = matricula.value.toUpperCase();
        });
    }
});
