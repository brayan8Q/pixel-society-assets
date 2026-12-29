// Maquinita de tres rodillos que se juega de verdad: el jugador se acerca, oprime E (o clic) y se gasta un crédito por giro.
#pragma once
#include "CoreMinimal.h"
#include "GameFramework/Actor.h"
#include "Tragamonedas.generated.h"

class UStaticMeshComponent; class UTextRenderComponent; class UPointLightComponent; class USoundBase;

UCLASS()
class VEGAS_API ATragamonedas : public AActor
{
	GENERATED_BODY()
public:
	ATragamonedas();
	virtual void BeginPlay() override;
	virtual void Tick(float Dt) override;

	/** Gira si hay créditos y la máquina está quieta. Devuelve si arrancó. */
	UFUNCTION(BlueprintCallable, Category = "Vegas") bool Jugar();
	/** Pago de una jugada en créditos por crédito apostado (función pura, para poder comprobarla). */
	static int32 Pago(int32 A, int32 B, int32 C);

	UPROPERTY(VisibleAnywhere, BlueprintReadOnly, Category = "Vegas") TObjectPtr<USceneComponent> Raiz;
	UPROPERTY(VisibleAnywhere, BlueprintReadOnly, Category = "Vegas") TObjectPtr<UStaticMeshComponent> Rodillo0;
	UPROPERTY(VisibleAnywhere, BlueprintReadOnly, Category = "Vegas") TObjectPtr<UStaticMeshComponent> Rodillo1;
	UPROPERTY(VisibleAnywhere, BlueprintReadOnly, Category = "Vegas") TObjectPtr<UStaticMeshComponent> Rodillo2;
	UPROPERTY(VisibleAnywhere, BlueprintReadOnly, Category = "Vegas") TObjectPtr<UTextRenderComponent> Letrero;
	UPROPERTY(VisibleAnywhere, BlueprintReadOnly, Category = "Vegas") TObjectPtr<UPointLightComponent> Luz;
	UPROPERTY(EditAnywhere, BlueprintReadWrite, Category = "Vegas") TObjectPtr<USoundBase> SonidoGiro;
	UPROPERTY(EditAnywhere, BlueprintReadWrite, Category = "Vegas") TObjectPtr<USoundBase> SonidoFreno;
	UPROPERTY(EditAnywhere, BlueprintReadWrite, Category = "Vegas") TObjectPtr<USoundBase> SonidoPremio;

	/** Créditos del jugador, los mismos en todas las máquinas. */
	static int32 Creditos;

private:
	UStaticMeshComponent* Rodillo(int32 i) const { return i == 0 ? Rodillo0 : i == 1 ? Rodillo1 : Rodillo2; }
	void Pone(int32 i, float Grados); void Escribe();
	int32 Sale[3] = {0, 0, 0}; float Desde[3] = {0, 0, 0}; float Hasta[3] = {0, 0, 0}; bool Frenado[3] = {true, true, true};
	float T = -1.f; float Fiesta = 0.f; float Espera = 0.f; int32 Ultimo = 0; bool Cerca = false;
};
