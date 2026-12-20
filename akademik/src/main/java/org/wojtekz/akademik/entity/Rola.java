package org.wojtekz.akademik.entity;

/**
 * Rola użytkownika aplikacji: {@code KIEROWNIK} może wszystko, {@code PODGLAD} tylko ogląda dane.
 * <p>
 * Spring Security dostaje rolę jako uprawnienie z przedrostkiem {@code ROLE_},
 * np. {@code ROLE_KIEROWNIK}, i pod tą nazwą sprawdza ją w regułach dostępu.
 *
 * @author Wojciech Zaręba
 */
public enum Rola {
	KIEROWNIK,
	PODGLAD
}
