import '../core/api_client.dart';
import 'catalogo_service.dart';
import 'desempate_service.dart';
import 'propuesta_service.dart';
import 'sesion_service.dart';

/// Contenedor de servicios de la API para inyectarlos con Provider.
class AppServices {
  AppServices({
    required this.catalogo,
    required this.sesiones,
    required this.propuestas,
    required this.desempates,
  });

  factory AppServices.crear(ApiClient api) {
    return AppServices(
      catalogo: CatalogoService(api),
      sesiones: SesionService(api),
      propuestas: PropuestaService(api),
      desempates: DesempateService(api),
    );
  }

  final CatalogoService catalogo;
  final SesionService sesiones;
  final PropuestaService propuestas;
  final DesempateService desempates;
}
