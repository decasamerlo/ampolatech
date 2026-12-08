import { RegisterOrderBody } from "@/shared/api/generated-zod";

export const nameMessages = {
	patientName: "Informe o nome do paciente.",
	doctorName: "Informe o nome do médico.",
} as const;

export type NameField = keyof typeof nameMessages;

// The spec states that a name is present; the domain refuses a blank one,
// which the form refuses too, before any request (docs/conventions/api.md).
// A name is blank when every character is one Java's String.isBlank counts
// as whitespace, the ranges below, as the app_order table's checks list
// them: JavaScript's trim() also removes U+00A0, U+2007, U+202F and U+FEFF,
// which the domain keeps.
const javaWhitespace: [number, number][] = [
	[0x0009, 0x000d],
	[0x001c, 0x0020],
	[0x1680, 0x1680],
	[0x2000, 0x2006],
	[0x2008, 0x200a],
	[0x2028, 0x2029],
	[0x205f, 0x205f],
	[0x3000, 0x3000],
];

const isJavaWhitespace = (character: string) => {
	const codePoint = character.codePointAt(0) ?? 0;
	return javaWhitespace.some(
		([first, last]) => first <= codePoint && codePoint <= last,
	);
};

const notBlank = (name: string) =>
	Array.from(name).some((character) => !isJavaWhitespace(character));

/** The two names as the spec's schema has them, neither blank. */
export const namesSchema = RegisterOrderBody.pick({
	patientName: true,
	doctorName: true,
}).extend({
	patientName: RegisterOrderBody.shape.patientName.refine(notBlank),
	doctorName: RegisterOrderBody.shape.doctorName.refine(notBlank),
});

/**
 * The form's own message for each refusal of a name, so no message of
 * zod's, which come in English, ever shows.
 */
export const namesSchemaOptions = {
	error: (issue: { path?: PropertyKey[] }) =>
		nameMessages[issue.path?.[0] as NameField],
};
