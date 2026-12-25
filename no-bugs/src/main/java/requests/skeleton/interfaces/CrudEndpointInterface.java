package requests.skeleton.interfaces;

import models.BaseModel;

import java.util.Objects;

public interface CrudEndpointInterface {
    Object post(BaseModel model);
    Object get(long id);
    Object update(long id, BaseModel baseModel);
    Object delete(long id);
}
