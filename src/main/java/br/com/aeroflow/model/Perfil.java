package br.com.aeroflow.model;

public enum Perfil {
    USUARIO("Usuário"), OPERADOR("Operador"), ADMIN("Administrador");

    private final String descricao;

    Perfil(String descricao) { this.descricao = descricao; }
    public String getDescricao() { return descricao; }
}
