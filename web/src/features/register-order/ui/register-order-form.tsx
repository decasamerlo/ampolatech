import { zodResolver } from "@hookform/resolvers/zod";
import { useQueryClient } from "@tanstack/react-query";
import { useId, useState } from "react";
import { useForm } from "react-hook-form";
import type { z } from "zod";
import {
	getListOrdersQueryKey,
	useRegisterOrder,
} from "@/shared/api/generated/orders/orders";
import { useRegisterPrescription } from "@/shared/api/generated/prescriptions/prescriptions";
import { Button } from "@/shared/ui/button";
import { FileInput } from "@/shared/ui/file-input";
import { Input } from "@/shared/ui/input";
import { Label } from "@/shared/ui/label";
import { RequestId } from "@/shared/ui/request-id";
import { namesSchema, namesSchemaOptions } from "../model/names-schema";
import { noRefusal, type Refusal, refusalOf } from "../model/refusal";
import { PickedFiles } from "./picked-files";

type Names = z.infer<typeof namesSchema>;

/**
 * Registers an order with the patient's and the doctor's names and, when
 * files are picked, the prescription they make, registered first. Without
 * `canRegisterPrescription`, the form has no picker and registers the order
 * alone.
 */
export function RegisterOrderForm({
	canRegisterPrescription,
}: {
	canRegisterPrescription: boolean;
}) {
	const id = useId();
	const queryClient = useQueryClient();
	const registerPrescription = useRegisterPrescription();
	const registerOrder = useRegisterOrder();
	const [files, setFiles] = useState<File[]>([]);
	// The prescription the picked files were registered as, held after the
	// order's request fails, so the next send registers the order alone.
	const [prescriptionId, setPrescriptionId] = useState<string>();
	const [refusal, setRefusal] = useState<Refusal>(noRefusal);
	const {
		register,
		handleSubmit,
		reset,
		formState: { errors, isSubmitting },
	} = useForm<Names>({
		resolver: zodResolver(namesSchema, namesSchemaOptions),
		defaultValues: { patientName: "", doctorName: "" },
	});

	const pickFiles = (picked: File[]) => {
		setFiles(picked);
		setPrescriptionId(undefined);
		setRefusal((shown) => ({ ...shown, files: undefined, fileAt: {} }));
	};

	const readOrdersAgain = () =>
		queryClient.invalidateQueries({ queryKey: getListOrdersQueryKey() });

	const send = async (names: Names) => {
		setRefusal(noRefusal);
		let sentPrescriptionId = prescriptionId;
		try {
			if (files.length > 0 && sentPrescriptionId === undefined) {
				const prescription = await registerPrescription.mutateAsync({
					data: { files },
				});
				sentPrescriptionId = prescription.id;
				setPrescriptionId(prescription.id);
			}
			await registerOrder.mutateAsync({
				data: { ...names, prescriptionId: sentPrescriptionId },
			});
		} catch (error) {
			const refused = refusalOf(error as Error);
			if (refused.forgetPrescription) {
				setPrescriptionId(undefined);
			}
			setRefusal(refused);
			if (refused.mayHaveLanded) {
				// The list the alert sends the person to check is then the
				// current one. Left unawaited: awaited, its retries while the
				// API stays unreached would keep the button disabled.
				void readOrdersAgain();
			}
			return;
		}

		reset();
		pickFiles([]);
		await readOrdersAgain();
	};

	const patientError = errors.patientName?.message ?? refusal.names.patientName;
	const doctorError = errors.doctorName?.message ?? refusal.names.doctorName;
	return (
		<form
			aria-labelledby={`${id}-heading`}
			noValidate
			onSubmit={handleSubmit(send)}
			className="space-y-4 rounded-lg border border-slate-200 bg-white p-4"
		>
			<h2 id={`${id}-heading`} className="text-lg font-semibold">
				Novo pedido
			</h2>
			<div className="space-y-2">
				<Label htmlFor={`${id}-patient`}>Nome do paciente</Label>
				<Input
					id={`${id}-patient`}
					aria-invalid={patientError !== undefined}
					aria-describedby={patientError && `${id}-patient-error`}
					{...register("patientName")}
				/>
				{patientError && (
					<p id={`${id}-patient-error`} className="text-sm text-red-700">
						{patientError}
					</p>
				)}
			</div>
			<div className="space-y-2">
				<Label htmlFor={`${id}-doctor`}>Nome do médico</Label>
				<Input
					id={`${id}-doctor`}
					aria-invalid={doctorError !== undefined}
					aria-describedby={doctorError && `${id}-doctor-error`}
					{...register("doctorName")}
				/>
				{doctorError && (
					<p id={`${id}-doctor-error`} className="text-sm text-red-700">
						{doctorError}
					</p>
				)}
			</div>
			{canRegisterPrescription && (
				<div className="space-y-2">
					<Label htmlFor={`${id}-files`}>Receita (opcional)</Label>
					<FileInput
						id={`${id}-files`}
						// The three types a prescription is registered with.
						accept="image/jpeg,image/png,application/pdf"
						aria-invalid={refusal.files !== undefined}
						aria-describedby={refusal.files && `${id}-files-error`}
						files={files}
						onFilesChange={pickFiles}
					/>
					{refusal.files && (
						<p id={`${id}-files-error`} className="text-sm text-red-700">
							{refusal.files}
						</p>
					)}
					<PickedFiles files={files} refusals={refusal.fileAt} />
				</div>
			)}
			{refusal.alert && (
				<p role="alert" className="text-red-700">
					{refusal.alert}
				</p>
			)}
			{refusal.requestId && <RequestId id={refusal.requestId} />}
			<Button type="submit" disabled={isSubmitting}>
				Registrar pedido
			</Button>
		</form>
	);
}
