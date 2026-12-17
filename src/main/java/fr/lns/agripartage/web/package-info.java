/**
 * Couche web : écrans Thymeleaf, organisés par feature ({@code <Feature>VueController}, {@code <Feature>ClientApi}).
 * C'est un client HTTP de l'API REST : elle n'appelle ni Service ni Repository de la couche {@code api},
 * et n'en réutilise que les DTO et {@code ErreurReponse} (contrat d'échange JSON).
 */
package fr.lns.agripartage.web;
